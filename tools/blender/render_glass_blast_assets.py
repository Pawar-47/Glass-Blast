"""Render original Glass Blast crystal assets with Blender.

Usage:
  blender -b --python tools/blender/render_glass_blast_assets.py -- --output-dir /path/to/output

The script creates three transparent PNG renders: a jewel cluster, a trophy, and an
achievement medallion. Geometry and materials are original and procedural; no third-party
mesh or texture is embedded. Tested target: Blender 4.2+ (Eevee Next).
"""
from __future__ import annotations

import argparse
import math
import os
import sys

import bpy
from mathutils import Vector


def arguments():
    argv = sys.argv[sys.argv.index("--") + 1:] if "--" in sys.argv else []
    parser = argparse.ArgumentParser()
    parser.add_argument("--output-dir", default="app/src/main/res/drawable-nodpi")
    parser.add_argument("--resolution", type=int, default=1024)
    return parser.parse_args(argv)


def clear_scene():
    bpy.ops.object.select_all(action="SELECT")
    bpy.ops.object.delete(use_global=False)
    for datablocks in (bpy.data.meshes, bpy.data.curves, bpy.data.materials, bpy.data.cameras, bpy.data.lights):
        for block in list(datablocks):
            if block.users == 0:
                datablocks.remove(block)


def set_socket(node, names, value):
    for name in names:
        socket = node.inputs.get(name)
        if socket is not None:
            socket.default_value = value
            return


def glass_material(name, color):
    material = bpy.data.materials.new(name)
    material.diffuse_color = (*color, 1.0)
    material.use_nodes = True
    shader = material.node_tree.nodes.get("Principled BSDF")
    set_socket(shader, ("Base Color",), (*color, 1.0))
    # Layered optical glass: low metallic response, visible transmission, a high-IOR
    # body and a very clean coat preserve saturated colour while allowing light through.
    set_socket(shader, ("Metallic",), 0.0)
    set_socket(shader, ("Roughness",), 0.025)
    set_socket(shader, ("IOR",), 1.46)
    set_socket(shader, ("Transmission Weight", "Transmission"), 1.0)
    set_socket(shader, ("Coat Weight", "Clearcoat"), 0.35)
    set_socket(shader, ("Coat Roughness", "Clearcoat Roughness"), 0.035)
    set_socket(shader, ("Alpha",), 1.0)
    if hasattr(material, "surface_render_method"):
        material.surface_render_method = "DITHERED"
    return material


def facet_materials(name, color):
    """Subtle face-to-face colour shifts make each cut facet catch light independently."""
    variants = []
    for index, factor in enumerate((0.86, 0.94, 1.0, 1.06, 0.97)):
        tint = tuple(min(1.0, channel * factor + (0.025 if index == 0 else 0.0)) for channel in color)
        variants.append(glass_material(f"{name} facet {index + 1}", tint))
    return variants


def metal_material(name, color, metallic=0.86, roughness=0.2):
    material = bpy.data.materials.new(name)
    material.diffuse_color = (*color, 1.0)
    material.use_nodes = True
    shader = material.node_tree.nodes.get("Principled BSDF")
    set_socket(shader, ("Base Color",), (*color, 1.0))
    set_socket(shader, ("Metallic",), metallic)
    set_socket(shader, ("Roughness",), roughness)
    set_socket(shader, ("Coat Weight", "Clearcoat"), 0.35)
    return material


def faceted_gem(name, location, scale, material):
    # A proper brilliant-cut silhouette: broad table, crown, narrow girdle and a deep pavilion.
    sides = 8
    rings = (
        (0.34, 0.48),   # broad polished table
        (0.48, 0.27),   # crown star
        (0.58, 0.06),   # upper crown
        (0.56, -0.04),  # narrow girdle
        (0.40, -0.31),  # upper pavilion
        (0.23, -0.62),  # lower pavilion
        (0.018, -0.86), # pointed culet
    )
    vertices = []
    for ring_index, (radius, z) in enumerate(rings):
        phase = math.pi / sides if ring_index % 2 else 0.0
        for i in range(sides):
            angle = (2.0 * math.pi * i / sides) + phase
            vertices.append((math.cos(angle) * radius, math.sin(angle) * radius, z))
    faces = []
    face_tags = []
    for ring in range(len(rings) - 1):
        for i in range(sides):
            a = ring * sides + i
            b = ring * sides + (i + 1) % sides
            c = (ring + 1) * sides + (i + 1) % sides
            d = (ring + 1) * sides + i
            # Split every girdle panel into two differently oriented triangular facets.
            if (i + ring) % 2:
                faces.extend(((a, b, d), (b, c, d)))
            else:
                faces.extend(((a, b, c), (a, c, d)))
            face_tags.extend(((i + ring) % 5, (i * 2 + ring + 2) % 5))
    faces.append(tuple(range(sides)))
    # Keep the camera-facing table richly coloured; the brightest facets belong on the crown.
    face_tags.append(0)
    faces.append(tuple((len(rings) - 1) * sides + i for i in reversed(range(sides))))
    face_tags.append(0)
    mesh = bpy.data.meshes.new(name + " Brilliant Cut")
    mesh.from_pydata(vertices, [], faces)
    mesh.update()
    obj = bpy.data.objects.new(name, mesh)
    bpy.context.collection.objects.link(obj)
    obj.location = location
    obj.rotation_euler[0] = math.pi / 2.0
    # A slight three-quarter turn reveals pavilion depth instead of presenting a flat
    # bright table directly to the camera.
    obj.rotation_euler[1] = math.radians(29.0)
    obj.scale = scale
    variants = facet_materials(name, material)
    for variant in variants:
        mesh.materials.append(variant)
    for polygon, tag in zip(mesh.polygons, face_tags):
        polygon.material_index = tag
        polygon.use_smooth = False
    bevel = obj.modifiers.new("Precision facet edge glints", "BEVEL")
    bevel.width = 0.003
    bevel.segments = 2
    bevel.limit_method = "ANGLE"
    return obj


def cylinder(name, radius, depth, location, material, bevel=0.04):
    bpy.ops.mesh.primitive_cylinder_add(vertices=96, radius=radius, depth=depth, location=location)
    obj = bpy.context.object
    obj.name = name
    obj.data.materials.append(material)
    if bevel:
        modifier = obj.modifiers.new("Machined edge glints", "BEVEL")
        modifier.width = bevel
        modifier.segments = 3
        obj.modifiers.new("Weighted normals", "WEIGHTED_NORMAL")
    return obj


def ribbon_tail(name, center_x, material):
    """A bevelled medal ribbon tail, placed behind the coin and visible below it."""
    width = 0.19
    points = (
        (-width, 0.56),
        (width, 0.56),
        (width, -1.62),
        (0.0, -1.38),
        (-width, -1.62),
    )
    front_y, back_y = 0.06, 0.24
    vertices = [(center_x + x, y, z) for y in (front_y, back_y) for x, z in points]
    count = len(points)
    faces = [tuple(range(count)), tuple(reversed(range(count, count * 2)))]
    for i in range(count):
        nxt = (i + 1) % count
        faces.append((i, nxt, count + nxt, count + i))
    mesh = bpy.data.meshes.new(name + " ribbon mesh")
    mesh.from_pydata(vertices, [], faces)
    mesh.materials.append(material)
    mesh.update()
    obj = bpy.data.objects.new(name, mesh)
    bpy.context.collection.objects.link(obj)
    bevel = obj.modifiers.new("Softly bevelled ribbon edges", "BEVEL")
    bevel.width = 0.025
    bevel.segments = 3
    obj.modifiers.new("Ribbon weighted normals", "WEIGHTED_NORMAL")
    return obj


def lathe(name, profile, material, segments=96):
    vertices = []
    for radius, z in profile:
        for i in range(segments):
            angle = 2.0 * math.pi * i / segments
            vertices.append((math.cos(angle) * radius, math.sin(angle) * radius, z))
    faces = []
    for ring in range(len(profile) - 1):
        for i in range(segments):
            a = ring * segments + i
            b = ring * segments + (i + 1) % segments
            c = (ring + 1) * segments + (i + 1) % segments
            d = (ring + 1) * segments + i
            faces.append((a, b, c, d))
    mesh = bpy.data.meshes.new(name + " turned mesh")
    mesh.from_pydata(vertices, [], faces)
    mesh.materials.append(material)
    mesh.update()
    obj = bpy.data.objects.new(name, mesh)
    bpy.context.collection.objects.link(obj)
    bevel = obj.modifiers.new("Polished profile edges", "BEVEL")
    bevel.width = 0.018
    bevel.segments = 3
    obj.modifiers.new("Weighted normals", "WEIGHTED_NORMAL")
    return obj


def area_light(name, location, energy, color, size, target=(0, 0, 0)):
    bpy.ops.object.light_add(type="AREA", location=location)
    light = bpy.context.object
    light.name = name
    light.data.energy = energy
    light.data.color = color
    light.data.shape = "DISK"
    light.data.size = size
    light.rotation_euler = (Vector(target) - light.location).to_track_quat("-Z", "Y").to_euler()


def setup_camera(target=(0, 0, 0), distance=8.0, height=1.3, ortho=4.0):
    bpy.ops.object.camera_add(location=(0, -distance, height))
    camera = bpy.context.object
    camera.name = "Asset render camera"
    camera.rotation_euler = (Vector(target) - camera.location).to_track_quat("-Z", "Y").to_euler()
    camera.data.type = "ORTHO"
    camera.data.ortho_scale = ortho
    bpy.context.scene.camera = camera


def setup_render(path, resolution):
    scene = bpy.context.scene
    scene.render.engine = "BLENDER_EEVEE_NEXT"
    scene.eevee.taa_render_samples = 256
    # Eevee Next ray tracing is required for transmission/reflection to read as glass.
    if hasattr(scene.eevee, "use_raytracing"):
        scene.eevee.use_raytracing = True
    scene.render.resolution_x = resolution
    scene.render.resolution_y = resolution
    scene.render.resolution_percentage = 100
    scene.render.image_settings.file_format = "PNG"
    scene.render.image_settings.color_mode = "RGBA"
    scene.render.film_transparent = True
    scene.view_settings.view_transform = "AgX"
    scene.render.image_settings.color_depth = "8"
    scene.render.film_transparent = True
    scene.render.filepath = path
    scene.world.color = (0.018, 0.008, 0.045)
    if scene.world and scene.world.use_nodes:
        world_bg = scene.world.node_tree.nodes.get("Background")
        if world_bg:
            world_bg.inputs["Color"].default_value = (0.16, 0.12, 0.28, 1.0)
            world_bg.inputs["Strength"].default_value = 0.45


def render_cluster(output, resolution):
    clear_scene()
    purple = glass_material("Amethyst optical glass", (0.30, 0.055, 0.82))
    blue = glass_material("Sapphire optical glass", (0.025, 0.24, 0.92))
    amber = glass_material("Golden amber optical glass", (1.0, 0.39, 0.035))
    faceted_gem("Hero central amethyst", (0, 0, 0.12), (1.12, 1.0, 1.12), (0.30, 0.055, 0.82))
    faceted_gem("Left sapphire", (-0.86, 0.04, -0.20), (0.74, 0.76, 0.76), (0.025, 0.24, 0.92))
    faceted_gem("Right golden citrine", (0.86, 0.04, -0.20), (0.74, 0.76, 0.76), (1.0, 0.39, 0.035))
    # Small cut-glass accents create a more deliberate jewel cluster silhouette.
    faceted_gem("Floating rose quartz", (-0.56, 0.10, 0.86), (0.27, 0.28, 0.27), (0.95, 0.24, 0.62))
    faceted_gem("Floating ice crystal", (0.58, 0.12, 0.78), (0.22, 0.25, 0.22), (0.30, 0.78, 1.0))
    area_light("Large lavender softbox", (-3.5, -4.0, 4.8), 520, (0.72, 0.58, 1.0), 3.0)
    area_light("Cool cyan rim strip", (3.0, 1.8, 2.8), 680, (0.34, 0.78, 1.0), 2.0)
    area_light("Warm top strip", (0.2, -1.0, 5.0), 430, (1.0, 0.72, 0.42), 1.6)
    area_light("Front softbox", (0.0, -4.5, 0.4), 360, (1.0, 0.94, 1.0), 2.5)
    area_light("Narrow white glass strip", (-1.2, -3.0, 1.6), 240, (1.0, 1.0, 1.0), 0.45)
    area_light("Lower cyan bounce", (2.0, -2.0, -1.4), 190, (0.22, 0.72, 1.0), 1.2)
    setup_camera(target=(0, 0, 0.08), distance=7.8, height=1.25, ortho=3.75)
    setup_render(output, resolution)
    bpy.ops.render.render(write_still=True)


def render_trophy(output, resolution):
    clear_scene()
    gold = metal_material("Champagne gold", (0.95, 0.58, 0.12))
    gold_light = metal_material("Pale polished gold", (1.0, 0.78, 0.34), 0.9, 0.14)
    amethyst = (0.32, 0.06, 0.88)
    trophy_glass = glass_material("Deep amethyst trophy crystal", (0.28, 0.10, 0.72))
    lathe("Sculpted translucent trophy bowl", ((0.30, 0.36), (0.43, 0.43), (0.58, 0.82), (0.64, 1.16), (0.56, 1.22), (0.48, 0.82), (0.30, 0.55)), trophy_glass)
    for x in (-0.58, 0.58):
        bpy.ops.mesh.primitive_torus_add(major_radius=0.28, minor_radius=0.065, major_segments=64, minor_segments=16, location=(x, 0, 0.98), rotation=(math.pi / 2, 0, 0))
        handle = bpy.context.object
        handle.name = "Swept trophy handle"
        handle.scale = (1.0, 1.25, 1.0)
        handle.data.materials.append(gold)
    cylinder("Trophy neck", 0.22, 0.28, (0, 0, 0.28), gold)
    cylinder("Trophy foot", 0.55, 0.16, (0, 0, 0.12), gold_light)
    cylinder("Trophy plinth", 0.72, 0.18, (0, 0, -0.02), gold)
    # Rolled rim and engraved collar give the cup a crafted, premium silhouette.
    bpy.ops.mesh.primitive_torus_add(major_radius=0.60, minor_radius=0.045, major_segments=96, minor_segments=20, location=(0, 0, 1.17))
    bpy.context.object.name = "Polished trophy rolled lip"
    bpy.context.object.data.materials.append(gold)
    bpy.ops.mesh.primitive_torus_add(major_radius=0.25, minor_radius=0.035, major_segments=72, minor_segments=16, location=(0, 0, 0.38))
    bpy.context.object.name = "Trophy neck collar"
    bpy.context.object.data.materials.append(gold_light)
    faceted_gem("Amethyst trophy centrepiece", (0, -0.55, 0.88), (0.43, 0.30, 0.43), amethyst)
    faceted_gem("Left sapphire trophy accent", (-0.34, -0.48, 0.66), (0.13, 0.12, 0.13), (0.04, 0.30, 0.95))
    faceted_gem("Right sapphire trophy accent", (0.34, -0.48, 0.66), (0.13, 0.12, 0.13), (0.04, 0.30, 0.95))
    area_light("Gold key softbox", (-3.0, -4.0, 4.0), 950, (1.0, 0.72, 0.38), 3.5)
    area_light("Cool edge softbox", (3.0, 1.2, 2.5), 1150, (0.52, 0.48, 1.0), 2.8)
    area_light("Top highlight", (0.0, -1.0, 5.0), 650, (1.0, 0.9, 0.68), 2.0)
    setup_camera(target=(0, 0, 0.58), distance=8.2, height=1.55, ortho=3.1)
    setup_render(output, resolution)
    bpy.ops.render.render(write_still=True)


def render_medallion(output, resolution):
    clear_scene()
    gold = metal_material("Medal warm gold", (0.98, 0.64, 0.16))
    purple = (0.38, 0.08, 0.94)
    blue = (0.04, 0.32, 0.98)
    ribbon_tail("Left amethyst award ribbon", -0.40, metal_material("Violet ribbon satin", (0.30, 0.08, 0.72), 0.42, 0.28))
    ribbon_tail("Right sapphire award ribbon", 0.40, metal_material("Sapphire ribbon satin", (0.035, 0.25, 0.78), 0.42, 0.28))
    outer = cylinder("Medal outer rim", 1.0, 0.20, (0, 0, 0), gold, 0.06)
    outer.rotation_euler[0] = math.pi / 2.0
    inner = cylinder("Medal inner face", 0.84, 0.22, (0, -0.12, 0), glass_material("Amethyst medal glass", (0.30, 0.10, 0.72)), 0.035)
    inner.rotation_euler[0] = math.pi / 2.0
    faceted_gem("Medal centre jewel", (0, -0.28, 0.02), (0.62, 0.56, 0.62), purple)
    faceted_gem("Medal side glint left", (-0.58, -0.12, 0.02), (0.20, 0.18, 0.20), blue)
    faceted_gem("Medal side glint right", (0.58, -0.12, 0.02), (0.20, 0.18, 0.20), blue)
    area_light("Medal key", (-3.0, -4.0, 3.5), 900, (1.0, 0.78, 0.45), 3.0)
    area_light("Medal violet rim", (2.5, 1.0, 2.5), 1000, (0.56, 0.38, 1.0), 2.5)
    setup_camera(target=(0, 0, 0), distance=7.5, height=0.8, ortho=2.75)
    setup_render(output, resolution)
    bpy.ops.render.render(write_still=True)


def main():
    args = arguments()
    output_dir = os.path.abspath(args.output_dir)
    os.makedirs(output_dir, exist_ok=True)
    render_cluster(os.path.join(output_dir, "glass_blast_hero_crystals.png"), args.resolution)
    render_trophy(os.path.join(output_dir, "glass_blast_trophy.png"), args.resolution)
    render_medallion(os.path.join(output_dir, "glass_blast_achievement_medal.png"), args.resolution)
    print("Glass Blast assets rendered to:", output_dir)


if __name__ == "__main__":
    main()
