import json, os, sys, struct

g = sys.argv[1]
COMP = {5120: ('b', 1), 5121: ('B', 1), 5122: ('h', 2), 5123: ('H', 2), 5125: ('I', 4), 5126: ('f', 4)}
NCOMP = {'SCALAR': 1, 'VEC2': 2, 'VEC3': 3, 'VEC4': 4}

total_mesh = 0
total_color = 0
models_with = 0
nonwhite_models = []
for fn in sorted(os.listdir(g)):
    if not fn.endswith('.gltf'):
        continue
    with open(os.path.join(g, fn), 'r', encoding='utf-8') as f:
        j = json.load(f)
    bins = {}
    for b in j['buffers']:
        with open(os.path.join(g, b['uri']), 'rb') as bf:
            bins[j['buffers'].index(b)] = bf.read()
    total_mesh += sum(len(v) for v in bins.values())
    has = False
    for mi, m in enumerate(j.get('meshes', [])):
        for pi, p in enumerate(m['primitives']):
            attrs = p['attributes']
            if 'COLOR_0' not in attrs:
                continue
            has = True
            acc = j['accessors'][attrs['COLOR_0']]
            bv = j['bufferViews'][acc['bufferView']]
            fmt, sz = COMP[acc['componentType']]
            nc = NCOMP[acc['type']]
            stride = bv.get('byteStride', sz * nc)
            start = bv.get('byteOffset', 0) + acc.get('byteOffset', 0)
            data = bins[bv['buffer']]
            total_color += acc['count'] * sz * nc
            mn = [9e9] * nc
            mx = [-9e9] * nc
            for i in range(acc['count']):
                vals = struct.unpack_from('<' + fmt * nc, data, start + i * stride)
                for k in range(nc):
                    if vals[k] < mn[k]: mn[k] = vals[k]
                    if vals[k] > mx[k]: mx[k] = vals[k]
            norm = ''
            if acc.get('normalized'):
                norm = ' normalized'
            print(fn, 'prim', pi, 'acc', attrs['COLOR_0'], 'type', acc['componentType'], acc['type'] + norm,
                  'count', acc['count'], 'min', mn, 'max', mx)
    if has:
        models_with += 1
print('models_with_color', models_with, 'total_mesh', total_mesh, 'total_color_bytes_est', total_color)
