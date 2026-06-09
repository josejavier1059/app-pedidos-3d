import bpy
import sys
import math
from mathutils import Vector



argv =sys.argv
argv = argv[argv.index("--") +1:]
stl_path= argv[0]
out_path=argv[1]


bpy.ops.wm.read_factory_settings(use_empty=True)



# primero el stl
try:
    bpy.ops.wm.stl_import(filepath=stl_path)
except Exception:
    bpy.ops.preferences.addon_enable(module="io_mesh_stl")
    bpy.ops.import_mesh.stl(filepath=stl_path)


obj=None

for o in bpy.context.scene.objects:
    if o.type =='MESH':
        obj=o
        break
if obj is None:
    raise Exception("No se encontro el  MESH tras importar STL")


scene =bpy.context.scene
bpy.context.view_layer.objects.active=obj




try:
    bpy.ops.object.mode_set(mode='EDIT')
    bpy.ops.mesh.select_all(action='SELECT')
    bpy.ops.mesh.normals_make_consistent(inside=False)
    bpy.ops.object.mode_set(mode='OBJECT')
except Exception:
    bpy.ops.object.mode_set(mode='OBJECT')



 #el material
mat= bpy.data.materials.new(name="PreviewMat")
mat.use_nodes = True
nodes =mat.node_tree.nodes
bsdf= nodes.get("Principled BSDF")
if bsdf:
    bsdf.inputs["Base Color"].default_value =(0.55, 0.10,0.10, 1.0)

    bsdf.inputs["Roughness"].default_value =0.35

    bsdf.inputs["Metallic"].default_value= 0.0

    if "Specular" in bsdf.inputs:
        bsdf.inputs["Specular"].default_value= 0.55
    if "Specular IOR Level" in bsdf.inputs:
        bsdf.inputs["Specular IOR Level"].default_value=0.55

if obj.data.materials:
    obj.data.materials[0]= mat
else:
    obj.data.materials.append(mat)




# centrado
bpy.ops.object.origin_set(type='ORIGIN_GEOMETRY',center='BOUNDS')
obj.location = (0, 0, 0)

# creacion de world
if scene.world is None:
    scene.world = bpy.data.worlds.new("World")
world=scene.world
world.use_nodes= True
bg =world.node_tree.nodes.get("Background")

if bg:
    bg.inputs[0].default_value = (1.0,1.0, 1.0,1.0)
    bg.inputs[1].default_value = 2.5

# un buen suelo
bpy.ops.mesh.primitive_plane_add(size=10, location=(0, 0,-0.001))
plane =bpy.context.active_object

plane_mat= bpy.data.materials.new(name="PlaneMat")
plane_mat.use_nodes= True
pbsdf =plane_mat.node_tree.nodes.get("Principled BSDF")
if pbsdf:
    pbsdf.inputs["Base Color"].default_value =(0.98, 0.98,0.98, 1.0)
    pbsdf.inputs["Roughness"].default_value =0.90
plane.data.materials.append(plane_mat)

# aqui las luces
def add_area_light(name, loc, energy, size=3.0):
    ld =bpy.data.lights.new(name=name,type='AREA')
    ld.energy =energy

    lo =bpy.data.objects.new(name=name, object_data=ld)
    bpy.context.collection.objects.link(lo)
    lo.location =loc
    lo.scale = (size, size,size)
    return lo


add_area_light("Key", (4, -4, 5),  energy=5200,size=3.0)
add_area_light("Fill", (-5, -2,3), energy=3000, size=4.0)
add_area_light("Rim",  (0,6, 5), energy=2000, size=3.0)

# la camara
cam_data =bpy.data.cameras.new("Cam")
cam=bpy.data.objects.new("Cam",cam_data)
bpy.context.collection.objects.link(cam)
scene.camera= cam

bpy.context.view_layer.update()
bbox =[obj.matrix_world @ Vector(corner) for corner in obj.bound_box]
xs = [v.x for v in bbox]; ys = [v.y for v in bbox]; zs = [v.z for v in bbox]
cx= (max(xs) +min(xs)) *0.5
cy= (max(ys)+ min(ys)) *0.5
cz = (max(zs) +min(zs)) *0.5
size =max(max(xs)-min(xs), max(ys)-min(ys),max(zs)-min(zs))
dist= max(3.0,size * 2.8)

cam.location = (cx+ dist, cy - dist,cz + dist)
cam.rotation_euler =(math.radians(55),0, math.radians(45))


scene.view_settings.view_transform ='Filmic'
scene.view_settings.look= 'High Contrast'
scene.view_settings.exposure =0.9
scene.view_settings.gamma =1.0






scene.render.engine = 'CYCLES'
scene.cycles.device ='CPU'
scene.cycles.samples= 96



scene.render.film_transparent = False
scene.render.image_settings.file_format ='PNG'
scene.render.resolution_x =512
scene.render.resolution_y= 512
scene.render.filepath = out_path




bpy.ops.render.render(write_still=True)
