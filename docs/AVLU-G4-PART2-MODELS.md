# Avlu G4 Part 2 - Hazir model listesi (AI Studio entegrasyon rehberi)

Kaynak: `model_sources/prepared_g4/manifest.json` (main 6cd64d7). Bu belge el ile uretilmis bir ozettir; celiski olursa manifest.json esastir. Tum dosyalar APK disindadir; secilenler `app/src/main/assets/avlu_models/` altina katalog/test entegrasyonuyla alinir.

Part 2a onerisi: asagidaki MegaKit bolumunun tamami (68 model). Part 2b: Ultimate Crops bolumu (102 model); ekin asamalari (`1-4/crop/harvested`) mevcut ekim-buyume-hasat dongusune eslenir, prosedurel yedekler korunur.

## Stylized_Nature_MegaKit (68 model)

| Dosya (prepared_g4 altinda) | Kimlik | Kaynak model | Kategori | Ucgen | GLB bayt |
|---|---|---|---|---:|---:|
| `foliage/bushes/bush_common.glb` | `bush_common` | Bush_Common | FOLIAGE | 900 | 110076 |
| `foliage/bushes/bush_common_flowers.glb` | `bush_common_flowers` | Bush_Common_Flowers | FOLIAGE | 1368 | 214848 |
| `foliage/flowers/flower_3_group.glb` | `flower_3_group` | Flower_3_Group | FOLIAGE | 755 | 180200 |
| `foliage/flowers/flower_3_single.glb` | `flower_3_single` | Flower_3_Single | FOLIAGE | 285 | 163224 |
| `foliage/flowers/flower_4_group.glb` | `flower_4_group` | Flower_4_Group | FOLIAGE | 1450 | 207940 |
| `foliage/flowers/flower_4_single.glb` | `flower_4_single` | Flower_4_Single | FOLIAGE | 642 | 176244 |
| `foliage/flowers/petal_1.glb` | `petal_1` | Petal_1 | FOLIAGE | 13 | 67720 |
| `foliage/flowers/petal_2.glb` | `petal_2` | Petal_2 | FOLIAGE | 15 | 67808 |
| `foliage/flowers/petal_3.glb` | `petal_3` | Petal_3 | FOLIAGE | 15 | 67828 |
| `foliage/flowers/petal_4.glb` | `petal_4` | Petal_4 | FOLIAGE | 30 | 68352 |
| `foliage/flowers/petal_5.glb` | `petal_5` | Petal_5 | FOLIAGE | 15 | 67828 |
| `foliage/ground_cover/clover_1.glb` | `clover_1` | Clover_1 | FOLIAGE | 379 | 98824 |
| `foliage/ground_cover/clover_2.glb` | `clover_2` | Clover_2 | FOLIAGE | 615 | 106884 |
| `foliage/ground_cover/fern_1.glb` | `fern_1` | Fern_1 | FOLIAGE | 288 | 97304 |
| `foliage/ground_cover/grass_common_short.glb` | `grass_common_short` | Grass_Common_Short | FOLIAGE | 155 | 12468 |
| `foliage/ground_cover/grass_common_tall.glb` | `grass_common_tall` | Grass_Common_Tall | FOLIAGE | 326 | 19496 |
| `foliage/ground_cover/grass_wispy_short.glb` | `grass_wispy_short` | Grass_Wispy_Short | FOLIAGE | 494 | 30744 |
| `foliage/ground_cover/grass_wispy_tall.glb` | `grass_wispy_tall` | Grass_Wispy_Tall | FOLIAGE | 622 | 34908 |
| `foliage/ground_cover/plant_1.glb` | `plant_1` | Plant_1 | FOLIAGE | 120 | 91372 |
| `foliage/ground_cover/plant_1_big.glb` | `plant_1_big` | Plant_1_Big | FOLIAGE | 360 | 102432 |
| `foliage/ground_cover/plant_7.glb` | `plant_7` | Plant_7 | FOLIAGE | 48 | 88748 |
| `foliage/ground_cover/plant_7_big.glb` | `plant_7_big` | Plant_7_Big | FOLIAGE | 112 | 92604 |
| `props/mushrooms/mushroom_common.glb` | `mushroom_common` | Mushroom_Common | PROP | 880 | 79216 |
| `props/mushrooms/mushroom_laetiporus.glb` | `mushroom_laetiporus` | Mushroom_Laetiporus | PROP | 3216 | 153296 |
| `props/rock_paths/rock_path_round_small_1.glb` | `rock_path_round_small_1` | RockPath_Round_Small_1 | PROP | 998 | 142464 |
| `props/rock_paths/rock_path_round_small_2.glb` | `rock_path_round_small_2` | RockPath_Round_Small_2 | PROP | 1126 | 154180 |
| `props/rock_paths/rock_path_round_small_3.glb` | `rock_path_round_small_3` | RockPath_Round_Small_3 | PROP | 1002 | 142012 |
| `props/rock_paths/rock_path_round_thin.glb` | `rock_path_round_thin` | RockPath_Round_Thin | PROP | 2254 | 270960 |
| `props/rock_paths/rock_path_round_wide.glb` | `rock_path_round_wide` | RockPath_Round_Wide | PROP | 3500 | 399780 |
| `props/rock_paths/rock_path_square_small_1.glb` | `rock_path_square_small_1` | RockPath_Square_Small_1 | PROP | 783 | 121836 |
| `props/rock_paths/rock_path_square_small_2.glb` | `rock_path_square_small_2` | RockPath_Square_Small_2 | PROP | 559 | 98024 |
| `props/rock_paths/rock_path_square_small_3.glb` | `rock_path_square_small_3` | RockPath_Square_Small_3 | PROP | 568 | 98604 |
| `props/rock_paths/rock_path_square_thin.glb` | `rock_path_square_thin` | RockPath_Square_Thin | PROP | 1793 | 228404 |
| `props/rock_paths/rock_path_square_wide.glb` | `rock_path_square_wide` | RockPath_Square_Wide | PROP | 2256 | 278464 |
| `rocks/boulders/rock_medium_1.glb` | `rock_medium_1` | Rock_Medium_1 | ROCK | 342 | 60688 |
| `rocks/boulders/rock_medium_2.glb` | `rock_medium_2` | Rock_Medium_2 | ROCK | 244 | 55200 |
| `rocks/boulders/rock_medium_3.glb` | `rock_medium_3` | Rock_Medium_3 | ROCK | 522 | 70412 |
| `rocks/pebbles/pebble_round_1.glb` | `pebble_round_1` | Pebble_Round_1 | ROCK | 136 | 53556 |
| `rocks/pebbles/pebble_round_2.glb` | `pebble_round_2` | Pebble_Round_2 | ROCK | 114 | 49584 |
| `rocks/pebbles/pebble_round_3.glb` | `pebble_round_3` | Pebble_Round_3 | ROCK | 128 | 51204 |
| `rocks/pebbles/pebble_round_4.glb` | `pebble_round_4` | Pebble_Round_4 | ROCK | 126 | 52244 |
| `rocks/pebbles/pebble_round_5.glb` | `pebble_round_5` | Pebble_Round_5 | ROCK | 124 | 51656 |
| `rocks/pebbles/pebble_square_1.glb` | `pebble_square_1` | Pebble_Square_1 | ROCK | 104 | 49716 |
| `rocks/pebbles/pebble_square_2.glb` | `pebble_square_2` | Pebble_Square_2 | ROCK | 78 | 46964 |
| `rocks/pebbles/pebble_square_3.glb` | `pebble_square_3` | Pebble_Square_3 | ROCK | 52 | 44216 |
| `rocks/pebbles/pebble_square_4.glb` | `pebble_square_4` | Pebble_Square_4 | ROCK | 48 | 43616 |
| `rocks/pebbles/pebble_square_5.glb` | `pebble_square_5` | Pebble_Square_5 | ROCK | 72 | 46644 |
| `rocks/pebbles/pebble_square_6.glb` | `pebble_square_6` | Pebble_Square_6 | ROCK | 65 | 45788 |
| `trees/common_tree_1.glb` | `common_tree_1` | CommonTree_1 | TREE | 6265 | 582576 |
| `trees/common_tree_2.glb` | `common_tree_2` | CommonTree_2 | TREE | 5648 | 514020 |
| `trees/common_tree_3.glb` | `common_tree_3` | CommonTree_3 | TREE | 3505 | 387980 |
| `trees/common_tree_4.glb` | `common_tree_4` | CommonTree_4 | TREE | 4066 | 398592 |
| `trees/common_tree_5.glb` | `common_tree_5` | CommonTree_5 | TREE | 3182 | 343988 |
| `trees/dead_tree_1.glb` | `dead_tree_1` | DeadTree_1 | TREE | 6169 | 450788 |
| `trees/dead_tree_2.glb` | `dead_tree_2` | DeadTree_2 | TREE | 6350 | 501704 |
| `trees/dead_tree_3.glb` | `dead_tree_3` | DeadTree_3 | TREE | 5802 | 443788 |
| `trees/dead_tree_4.glb` | `dead_tree_4` | DeadTree_4 | TREE | 5702 | 429604 |
| `trees/dead_tree_5.glb` | `dead_tree_5` | DeadTree_5 | TREE | 5648 | 421888 |
| `trees/pine_tree_1.glb` | `pine_tree_1` | Pine_1 | TREE | 3947 | 319020 |
| `trees/pine_tree_2.glb` | `pine_tree_2` | Pine_2 | TREE | 3648 | 301864 |
| `trees/pine_tree_3.glb` | `pine_tree_3` | Pine_3 | TREE | 4964 | 388808 |
| `trees/pine_tree_4.glb` | `pine_tree_4` | Pine_4 | TREE | 3370 | 298368 |
| `trees/pine_tree_5.glb` | `pine_tree_5` | Pine_5 | TREE | 1646 | 164504 |
| `trees/twisted_tree_1.glb` | `twisted_tree_1` | TwistedTree_1 | TREE | 6350 | 660428 |
| `trees/twisted_tree_2.glb` | `twisted_tree_2` | TwistedTree_2 | TREE | 6350 | 654396 |
| `trees/twisted_tree_3.glb` | `twisted_tree_3` | TwistedTree_3 | TREE | 6350 | 668656 |
| `trees/twisted_tree_4.glb` | `twisted_tree_4` | TwistedTree_4 | TREE | 6350 | 663380 |
| `trees/twisted_tree_5.glb` | `twisted_tree_5` | TwistedTree_5 | TREE | 6350 | 673544 |

Toplam: 68 model, 14324476 bayt.

## Ultimate_Crops (102 model)

| Dosya (prepared_g4 altinda) | Kimlik | Kaynak model | Kategori | Ucgen | GLB bayt |
|---|---|---|---|---:|---:|
| `crops/berries/bush_berries_1.glb` | `bush_berries_1` | BushBerries_1 | PROP | 88 | 9884 |
| `crops/berries/bush_berries_2.glb` | `bush_berries_2` | BushBerries_2 | PROP | 140 | 13248 |
| `crops/berries/bush_berries_3.glb` | `bush_berries_3` | BushBerries_3 | PROP | 164 | 15228 |
| `crops/berries/bush_berries_4.glb` | `bush_berries_4` | BushBerries_4 | PROP | 892 | 78872 |
| `crops/berries/bush_berries_crop.glb` | `bush_berries_crop` | BushBerries_Crop | PROP | 48 | 5408 |
| `crops/berries/bush_berries_harvested.glb` | `bush_berries_harvested` | BushBerries_Harvested | PROP | 364 | 32520 |
| `crops/cacti/cactus_1.glb` | `cactus_1` | Cactus_1 | PROP | 112 | 10916 |
| `crops/cacti/cactus_2.glb` | `cactus_2` | Cactus_2 | PROP | 220 | 24036 |
| `crops/cacti/cactus_3.glb` | `cactus_3` | Cactus_3 | PROP | 320 | 34236 |
| `crops/cacti/cactus_4.glb` | `cactus_4` | Cactus_4 | PROP | 1814 | 181132 |
| `crops/cacti/cactus_crop.glb` | `cactus_crop` | Cactus_Crop | PROP | 256 | 23936 |
| `crops/cacti/cactus_harvested.glb` | `cactus_harvested` | Cactus_Harvested | PROP | 1302 | 134868 |
| `crops/flowers/flower_1.glb` | `flower_1` | Flower_1 | PROP | 80 | 8244 |
| `crops/flowers/flower_2.glb` | `flower_2` | Flower_2 | PROP | 42 | 4892 |
| `crops/flowers/flower_3.glb` | `flower_3` | Flower_3 | PROP | 152 | 15536 |
| `crops/flowers/flower_4.glb` | `flower_4` | Flower_4 | PROP | 230 | 21844 |
| `crops/flowers/flowers_crop.glb` | `flowers_crop` | Flowers_Crop | PROP | 134 | 14056 |
| `crops/flowers/flowers_harvested.glb` | `flowers_harvested` | Flowers_Harvested | PROP | 100 | 9572 |
| `crops/fruit_trees/apple_1.glb` | `apple_1` | Apple_1 | PROP | 80 | 8324 |
| `crops/fruit_trees/apple_2.glb` | `apple_2` | Apple_2 | PROP | 252 | 27544 |
| `crops/fruit_trees/apple_3.glb` | `apple_3` | Apple_3 | PROP | 446 | 47336 |
| `crops/fruit_trees/apple_4.glb` | `apple_4` | Apple_4 | PROP | 1584 | 170824 |
| `crops/fruit_trees/apple_crop.glb` | `apple_crop` | Apple_Crop | PROP | 440 | 47568 |
| `crops/fruit_trees/apple_harvested.glb` | `apple_harvested` | Apple_Harvested | PROP | 984 | 100444 |
| `crops/fruit_trees/orange_1.glb` | `orange_1` | Orange_1 | PROP | 80 | 8324 |
| `crops/fruit_trees/orange_2.glb` | `orange_2` | Orange_2 | PROP | 252 | 27548 |
| `crops/fruit_trees/orange_3.glb` | `orange_3` | Orange_3 | PROP | 336 | 36212 |
| `crops/fruit_trees/orange_4.glb` | `orange_4` | Orange_4 | PROP | 1244 | 136372 |
| `crops/fruit_trees/orange_crop.glb` | `orange_crop` | Orange_Crop | PROP | 208 | 22640 |
| `crops/fruit_trees/orange_harvested.glb` | `orange_harvested` | Orange_Harvested | PROP | 744 | 77552 |
| `crops/fruit_trees/palm_tree_1.glb` | `palm_tree_1` | PalmTree_1 | PROP | 176 | 16580 |
| `crops/fruit_trees/palm_tree_2.glb` | `palm_tree_2` | PalmTree_2 | PROP | 776 | 70564 |
| `crops/fruit_trees/palm_tree_3.glb` | `palm_tree_3` | PalmTree_3 | PROP | 1220 | 109556 |
| `crops/fruit_trees/palm_tree_4.glb` | `palm_tree_4` | PalmTree_4 | PROP | 2100 | 199640 |
| `crops/fruit_trees/palm_tree_crop.glb` | `palm_tree_crop` | PalmTree_Crop | PROP | 82 | 11540 |
| `crops/fruit_trees/palm_tree_harvested.glb` | `palm_tree_harvested` | PalmTree_Harvested | PROP | 1772 | 157680 |
| `crops/fruits/coconut_half.glb` | `coconut_half` | Coconut_Half | PROP | 132 | 16944 |
| `crops/fruits/watermelon_1.glb` | `watermelon_1` | Watermelon_1 | PROP | 132 | 13420 |
| `crops/fruits/watermelon_2.glb` | `watermelon_2` | Watermelon_2 | PROP | 862 | 76448 |
| `crops/fruits/watermelon_3.glb` | `watermelon_3` | Watermelon_3 | PROP | 1752 | 152756 |
| `crops/fruits/watermelon_4.glb` | `watermelon_4` | Watermelon_4 | PROP | 2600 | 227168 |
| `crops/fruits/watermelon_crop.glb` | `watermelon_crop` | Watermelon_Crop | PROP | 220 | 21956 |
| `crops/fruits/watermelon_harvested.glb` | `watermelon_harvested` | Watermelon_Harvested | PROP | 2380 | 206496 |
| `crops/grains/corn_1.glb` | `corn_1` | Corn_1 | PROP | 88 | 8920 |
| `crops/grains/corn_2.glb` | `corn_2` | Corn_2 | PROP | 140 | 13392 |
| `crops/grains/corn_3.glb` | `corn_3` | Corn_3 | PROP | 348 | 31124 |
| `crops/grains/corn_4.glb` | `corn_4` | Corn_4 | PROP | 958 | 88764 |
| `crops/grains/corn_crop.glb` | `corn_crop` | Corn_Crop | PROP | 80 | 9736 |
| `crops/grains/corn_harvested.glb` | `corn_harvested` | Corn_Harvested | PROP | 638 | 57096 |
| `crops/grains/rice_1.glb` | `rice_1` | Rice_1 | PROP | 88 | 8920 |
| `crops/grains/rice_2.glb` | `rice_2` | Rice_2 | PROP | 294 | 26640 |
| `crops/grains/rice_3.glb` | `rice_3` | Rice_3 | PROP | 628 | 55368 |
| `crops/grains/rice_4.glb` | `rice_4` | Rice_4 | PROP | 1940 | 169244 |
| `crops/grains/rice_crop.glb` | `rice_crop` | Rice_Crop | PROP | 370 | 33188 |
| `crops/grains/wheat_1.glb` | `wheat_1` | Wheat_1 | PROP | 40 | 4792 |
| `crops/grains/wheat_2.glb` | `wheat_2` | Wheat_2 | PROP | 118 | 11480 |
| `crops/grains/wheat_3.glb` | `wheat_3` | Wheat_3 | PROP | 246 | 22412 |
| `crops/grains/wheat_4.glb` | `wheat_4` | Wheat_4 | PROP | 102 | 9464 |
| `crops/grains/wheat_crop.glb` | `wheat_crop` | Wheat_Crop | PROP | 612 | 50716 |
| `crops/grass/grass_1.glb` | `grass_1` | Grass_1 | PROP | 64 | 7104 |
| `crops/grass/grass_2.glb` | `grass_2` | Grass_2 | PROP | 64 | 7104 |
| `crops/grass/grass_3.glb` | `grass_3` | Grass_3 | PROP | 112 | 11476 |
| `crops/grass/grass_4.glb` | `grass_4` | Grass_4 | PROP | 192 | 18516 |
| `crops/mushrooms/mushroom_1.glb` | `mushroom_1` | Mushroom_1 | PROP | 160 | 15984 |
| `crops/mushrooms/mushroom_2.glb` | `mushroom_2` | Mushroom_2 | PROP | 604 | 57064 |
| `crops/mushrooms/mushroom_3.glb` | `mushroom_3` | Mushroom_3 | PROP | 920 | 83896 |
| `crops/mushrooms/mushroom_4.glb` | `mushroom_4` | Mushroom_4 | PROP | 1760 | 157200 |
| `crops/mushrooms/mushroom_crop.glb` | `mushroom_crop` | Mushroom_Crop | PROP | 1280 | 118520 |
| `crops/mushrooms/mushroom_harvested.glb` | `mushroom_harvested` | Mushroom_Harvested | PROP | 526 | 42572 |
| `crops/stalks/bamboo_1.glb` | `bamboo_1` | Bamboo_1 | PROP | 82 | 8556 |
| `crops/stalks/bamboo_2.glb` | `bamboo_2` | Bamboo_2 | PROP | 300 | 25792 |
| `crops/stalks/bamboo_3.glb` | `bamboo_3` | Bamboo_3 | PROP | 492 | 40860 |
| `crops/stalks/bamboo_4.glb` | `bamboo_4` | Bamboo_4 | PROP | 644 | 53220 |
| `crops/stalks/bamboo_crop.glb` | `bamboo_crop` | Bamboo_Crop | PROP | 108 | 10716 |
| `crops/vegetables/beet_1.glb` | `beet_1` | Beet_1 | PROP | 121 | 12508 |
| `crops/vegetables/beet_2.glb` | `beet_2` | Beet_2 | PROP | 217 | 20128 |
| `crops/vegetables/beet_3.glb` | `beet_3` | Beet_3 | PROP | 323 | 28288 |
| `crops/vegetables/beet_4.glb` | `beet_4` | Beet_4 | PROP | 480 | 41588 |
| `crops/vegetables/beet_crop.glb` | `beet_crop` | Beet_Crop | PROP | 165 | 15352 |
| `crops/vegetables/carrot_1.glb` | `carrot_1` | Carrot_1 | PROP | 88 | 8920 |
| `crops/vegetables/carrot_2.glb` | `carrot_2` | Carrot_2 | PROP | 262 | 25968 |
| `crops/vegetables/carrot_3.glb` | `carrot_3` | Carrot_3 | PROP | 408 | 36280 |
| `crops/vegetables/carrot_4.glb` | `carrot_4` | Carrot_4 | PROP | 514 | 47712 |
| `crops/vegetables/carrot_crop.glb` | `carrot_crop` | Carrot_Crop | PROP | 186 | 19740 |
| `crops/vegetables/lettuce_1.glb` | `lettuce_1` | Lettuce_1 | PROP | 88 | 9008 |
| `crops/vegetables/lettuce_2.glb` | `lettuce_2` | Lettuce_2 | PROP | 400 | 35920 |
| `crops/vegetables/lettuce_3.glb` | `lettuce_3` | Lettuce_3 | PROP | 612 | 56964 |
| `crops/vegetables/lettuce_4.glb` | `lettuce_4` | Lettuce_4 | PROP | 1392 | 126760 |
| `crops/vegetables/lettuce_crop.glb` | `lettuce_crop` | Lettuce_Crop | PROP | 448 | 38540 |
| `crops/vegetables/lettuce_harvested.glb` | `lettuce_harvested` | Lettuce_Harvested | PROP | 1280 | 117776 |
| `crops/vegetables/pumpkin_1.glb` | `pumpkin_1` | Pumpkin_1 | PROP | 132 | 13416 |
| `crops/vegetables/pumpkin_2.glb` | `pumpkin_2` | Pumpkin_2 | PROP | 862 | 76448 |
| `crops/vegetables/pumpkin_3.glb` | `pumpkin_3` | Pumpkin_3 | PROP | 1752 | 152752 |
| `crops/vegetables/pumpkin_4.glb` | `pumpkin_4` | Pumpkin_4 | PROP | 2896 | 251096 |
| `crops/vegetables/pumpkin_crop.glb` | `pumpkin_crop` | Pumpkin_Crop | PROP | 396 | 35724 |
| `crops/vegetables/pumpkin_harvested.glb` | `pumpkin_harvested` | Pumpkin_Harvested | PROP | 2540 | 220176 |
| `crops/vegetables/tomato_1.glb` | `tomato_1` | Tomato_1 | PROP | 60 | 6436 |
| `crops/vegetables/tomato_2.glb` | `tomato_2` | Tomato_2 | PROP | 266 | 24636 |
| `crops/vegetables/tomato_3.glb` | `tomato_3` | Tomato_3 | PROP | 1194 | 105808 |
| `crops/vegetables/tomato_4.glb` | `tomato_4` | Tomato_4 | PROP | 1518 | 142060 |
| `crops/vegetables/tomato_crop.glb` | `tomato_crop` | Tomato_Crop | PROP | 344 | 37220 |
| `crops/vegetables/tomato_harvested.glb` | `tomato_harvested` | Tomato_Harvested | PROP | 1358 | 120964 |

Toplam: 102 model, 5717888 bayt.

Notlar: agac/yaprak-cicek materyalleri MASK `alphaCutoff=0.2` (kaynak degeri) tasir; ayristirici materyal bazinda degeri okur. Ekin modelleri duz renkli OPAQUE GLB olup gomulu doku icermez. Pivot kararlari icin manifest kayitlarindaki `bounds` alani kullanilir.
