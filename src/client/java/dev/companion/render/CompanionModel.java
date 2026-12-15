package dev.companion.render;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.zip.GZIPInputStream;

/** Imports the supplied Blockbench/Mimodel Paimon rig and atlas. */
public final class CompanionModel {
    private static final int ATLAS_WIDTH = 4081;
    private static final int ATLAS_HEIGHT = 192;
    // The imported Head mesh itself is scaled to 0.5; facial overlays must match it.
    private static final String HEAD_PATH = "/Body/Neck/Head";
    private static final String HEAD_MESH_PATH = HEAD_PATH + "/#0";

    private final ModelPart root;
    private final Map<String, String> nodeIds = new HashMap<>();
    private final Map<String, float[]> scales = new HashMap<>();
    private final Map<String, float[]> baseRotations = new HashMap<>();
    private final Map<String, ModelPart> parts = new HashMap<>();
    private ModelPart eyeLeft, eyeRight, pupilLeft, pupilRight, shineLeft, shineRight;
    private ModelPart eyelidLeft, eyelidRight, mouthClosed, mouthOpen, mouthTongue;
    private float bodyBaseY;

    public CompanionModel() {
        try (InputStream input = CompanionModel.class.getResourceAsStream(
                "/assets/companion/models/paimon.json.gz")) {
            if (input == null) {
                throw new IllegalStateException("Missing Paimon model asset");
            }
            JsonObject model = JsonParser.parseReader(new InputStreamReader(
                    new GZIPInputStream(input), StandardCharsets.UTF_8)).getAsJsonObject();
            JsonObject atlas = model.getAsJsonObject("atlas");

            MeshDefinition mesh = new MeshDefinition();
            PartDefinition modelRoot = mesh.getRoot();
            AtomicInteger ids = new AtomicInteger();
            for (JsonElement element : model.getAsJsonArray("parts")) {
                addNode(modelRoot, element.getAsJsonObject(), "", atlas, ids);
            }

            this.root = LayerDefinition.create(mesh, ATLAS_WIDTH, ATLAS_HEIGHT).bakeRoot();
            for (String originalPath : nodeIds.keySet()) {
                ModelPart part = resolve(originalPath);
                if (part != null) {
                    parts.put(originalPath, part);
                    baseRotations.put(originalPath, new float[]{part.xRot, part.yRot, part.zRot});
                }
            }
            // The source rig was authored with exaggerated 55-degree arm angles.
            // Bring both sleeves down to a relaxed floating idle pose.
            setRestZ("/Body/Right Arm", (float) Math.toRadians(-18.0D));
            setRestZ("/Body/Left Arm", (float) Math.toRadians(18.0D));
            setRestZ("/Right Leg", (float) Math.toRadians(-7.0D));
            setRestZ("/Left Leg", (float) Math.toRadians(7.0D));

            for (Map.Entry<String, float[]> entry : scales.entrySet()) {
                ModelPart part = resolve(entry.getKey());
                if (part != null) {
                    float[] scale = entry.getValue();
                    part.xScale = scale[0];
                    part.yScale = scale[1];
                    part.zScale = scale[2];
                }
            }
            ModelPart bodyPart = resolve("/Body");
            this.bodyBaseY = bodyPart == null ? 0.0F : bodyPart.y;
            ModelPart face = resolve(HEAD_MESH_PATH);
            if (face != null) {
                eyeLeft = face.getChild("face_eye_left");
                eyeRight = face.getChild("face_eye_right");
                pupilLeft = face.getChild("face_pupil_left");
                pupilRight = face.getChild("face_pupil_right");
                shineLeft = face.getChild("face_shine_left");
                shineRight = face.getChild("face_shine_right");
                eyelidLeft = face.getChild("face_eyelid_left");
                eyelidRight = face.getChild("face_eyelid_right");
                mouthClosed = face.getChild("face_mouth");
                mouthOpen = face.getChild("face_mouth_open");
                mouthTongue = face.getChild("face_mouth_tongue");
            }
        } catch (Exception exception) {
            throw new IllegalStateException("Could not build Paimon's imported model", exception);
        }
    }

    private void addNode(PartDefinition parent, JsonObject node, String parentPath,
                         JsonObject atlas, AtomicInteger ids) {
        String originalName = getString(node, "name", "part");
        String path = parentPath + "/" + originalName;
        String id = "n" + ids.getAndIncrement();
        nodeIds.put(path, id);

        float[] position = vector(node.getAsJsonArray("position"), new float[]{0, 0, 0});

        // Move the shoulder pivots slightly outward so the hands do not merge
        // into the torso silhouette.
        if (path.equals("/Body/Right Arm")) position[0] -= 1.25F;
        if (path.equals("/Body/Left Arm")) position[0] += 1.25F;

        // Mimodel stores positions in a Y-up coordinate system; Minecraft ModelPart uses Y-down.
        position[1] = -position[1];
        float[] rotation = vector(node.getAsJsonArray("rotation"), new float[]{0, 0, 0});
        PartDefinition part = parent.addOrReplaceChild(id, CubeListBuilder.create(),
                PartPose.offsetAndRotation(position[0], position[1], position[2],
                        (float) Math.toRadians(-rotation[0]),
                        (float) Math.toRadians(rotation[1]),
                        (float) Math.toRadians(-rotation[2])));

        if (node.has("scale")) {
            float[] nodeScale = vector(node.getAsJsonArray("scale"), new float[]{1, 1, 1});
            // The three front fringe cards were reaching the eye line. Keep the
            // long side locks intact, but shorten only the fringe above the eyes.
            if (path.endsWith("/Pony F R") || path.endsWith("/Pony F L") || path.endsWith("/Pony F")) {
                nodeScale[1] = Math.min(nodeScale[1], 0.22F);
            }
            scales.put(path, nodeScale);
        }

        if (node.has("shapes") && node.get("shapes").isJsonArray()) {
            JsonArray shapes = node.getAsJsonArray("shapes");
            for (int i = 0; i < shapes.size(); i++) {
                PartDefinition shapePart = addShape(
                        part, shapes.get(i).getAsJsonObject(), path, i, atlas, ids);
                // Facial details must inherit the head cuboid's own 0.5 scale.
                if (HEAD_PATH.equals(path) && i == 0) {
                    addFace(shapePart, atlas);
                }
            }
        }

        if ("/Body".equals(path)) {
            addSkirt(part, atlas, ids);
        }

        if (node.has("parts") && node.get("parts").isJsonArray()) {
            for (JsonElement child : node.getAsJsonArray("parts")) {
                addNode(part, child.getAsJsonObject(), path, atlas, ids);
            }
        }
    }

    private PartDefinition addShape(PartDefinition parent, JsonObject shape, String path, int index,
                                    JsonObject atlas, AtomicInteger ids) {
        float[] from = vector(shape.getAsJsonArray("from"), new float[]{0, 0, 0});
        float[] to = vector(shape.getAsJsonArray("to"), new float[]{1, 1, 1});
        float x = Math.min(from[0], to[0]);
        // Convert Y-up Mimodel cuboids to Minecraft's Y-down model space.
        // The transformed top edge is -max(Y), while the dimensions stay positive.
        float y = -Math.max(from[1], to[1]);
        float z = Math.min(from[2], to[2]);
        float width = Math.abs(to[0] - from[0]);
        float height = Math.abs(to[1] - from[1]);
        float depth = Math.abs(to[2] - from[2]);
        if (depth < 0.02F) {
            z -= 0.025F;
            depth = 0.05F;
        }

        String type = getString(shape, "type", "block");
        String texture = getString(shape, "texture", "Default texture.png");
        String tint = getString(shape, "color_blend", "").toUpperCase(Locale.ROOT);
        // Prefer the exact texture+tint atlas region. Some block-shaped scarf pieces
        // use a tinted texture region (for example scarf 2.png|#575757), not a flat swatch.
        String atlasKey = texture + "|" + tint;
        JsonObject region = atlas.getAsJsonObject(atlasKey);
        if (region == null && "block".equals(type) && !tint.isEmpty()) {
            atlasKey = "material|" + tint;
            region = atlas.getAsJsonObject(atlasKey);
        }
        if (region == null) {
            atlasKey = texture + "|";
            region = atlas.getAsJsonObject(atlasKey);
        }
        if (region == null) {
            atlasKey = "Default texture.png|";
            region = atlas.getAsJsonObject(atlasKey);
        }
        if (region == null) {
            throw new IllegalStateException("Texture atlas has no region for " + atlasKey);
        }

        // UV coordinates in Mimodel are two-dimensional; keep both values rather than
        // interpreting them as a three-component position vector.
        float[] uv = vector2(shape.getAsJsonArray("uv"), new float[]{0, 0});
        int u = region.get("u").getAsInt();
        int v = region.get("v").getAsInt();

        if ("plane".equals(type) && shape.has("plane_uv")) {
            // Each plane has a dedicated atlas net: both broad faces use the same
            // original transparent texture crop instead of sampling adjacent atlas cells.
            float[] planeUv = vector2(shape.getAsJsonArray("plane_uv"), new float[]{u, v});
            u = Math.round(planeUv[0]);
            v = Math.round(planeUv[1]);
        } else {
            int solidIndex = solidAtlasIndex(atlasKey);
            if (solidIndex >= 0) {
                u = 1024 + solidIndex * 66;
                v = 2;
            }
            u += Math.round(uv[0]);
            v += Math.round(uv[1]);
        }

        CubeListBuilder cube;
        if ("/Body".equals(path) && index == 0 && "block".equals(type)) {
            JsonObject cream = atlas.getAsJsonObject("material|#FFE8C0");
            if (cream == null) throw new IllegalStateException("Missing cream swatch for Paimon torso.");
            int bodyU = cream.get("u").getAsInt();
            int bodyV = cream.get("v").getAsInt();
            cube = CubeListBuilder.create().texOffs(bodyU, bodyV)
                    // Narrow shoulders and chest.
                    .addBox(-5.5F, -16.0F, -5.5F, 11.0F, 10.5F, 11.0F)
                    // A gently wider waist and lower tunic.
                    .addBox(-6.3F, -7.0F, -6.0F, 12.6F, 5.0F, 12.0F)
                    // The short rounded hem creates a readable character silhouette.
                    .addBox(-7.1F, -3.0F, -6.7F, 14.2F, 3.2F, 13.4F);
        } else if (HEAD_PATH.equals(path) && index == 0 && "block".equals(type)) {
            // A gently stepped, rounded chibi head instead of one oversized cube.
            // The same cream material is used on all facets, so the face overlays
            // stay attached to one coherent front surface.
            cube = CubeListBuilder.create().texOffs(u, v)
                    .addBox(-6.0F, -14.0F, -7.0F, 12.0F, 14.0F, 14.0F)
                    .addBox(-8.0F, -11.0F, -6.0F, 16.0F, 9.0F, 12.0F)
                    .addBox(-5.0F, -16.0F, -5.0F, 10.0F, 2.0F, 10.0F)
                    .addBox(-5.0F, -2.0F, -5.0F, 10.0F, 2.0F, 10.0F);
        } else {
            cube = CubeListBuilder.create().texOffs(u, v)
                    .addBox(x, y, z, Math.max(width, 0.01F), Math.max(height, 0.01F), depth);
        }

        float[] position = vector(shape.getAsJsonArray("position"), new float[]{0, 0, 0});

        position[1] = -position[1];
        float[] rotation = vector(shape.getAsJsonArray("rotation"), new float[]{0, 0, 0});
        String id = "s" + ids.getAndIncrement();
        String shapePath = path + "/#" + index;
        nodeIds.put(shapePath, id);
        PartDefinition shapePart = parent.addOrReplaceChild(id, cube,
                PartPose.offsetAndRotation(position[0], position[1], position[2],
                        (float) Math.toRadians(-rotation[0]),
                        (float) Math.toRadians(rotation[1]),
                        (float) Math.toRadians(-rotation[2])));
        if ("/Body".equals(path) && index == 0) {
            scales.put(shapePath, new float[]{1.0F, 1.0F, 1.0F});
        } else if (shape.has("scale")) {
            float[] shapeScale = vector(shape.getAsJsonArray("scale"), new float[]{1, 1, 1});
            if ("/Body/Right Arm".equals(path) || "/Body/Left Arm".equals(path)) {
                if (index == 0) {
                    shapeScale = new float[]{0.22F, 0.38F, 0.34F};
                } else if (index == 2 || index == 3) {
                    shapeScale[2] = 0.34F;
                } else if (index == 5 || index == 7) {
                    shapeScale[2] = 0.28F;
                } else if (index == 1 || index == 4 || index == 6 || index == 8) {
                    shapeScale[2] = 0.30F;
                }
            } else if ("/Right Leg".equals(path) || "/Left Leg".equals(path)) {
                if (index == 0) shapeScale = new float[]{0.20F, 0.42F, 0.34F};
                if (index == 1) shapeScale = new float[]{0.21F, 0.29F, 0.34F};
                if (index == 2) shapeScale[2] = 0.34F;
                if (index == 3) shapeScale[2] = 0.30F;
            }
            scales.put(shapePath, shapeScale);
        }
        return shapePart;
    }

    private void addSkirt(PartDefinition body, JsonObject atlas, AtomicInteger ids) {
        JsonObject cream = atlas.getAsJsonObject("material|#FFE8C0");
        JsonObject gold = atlas.getAsJsonObject("material|#FFC656");
        if (cream == null || gold == null) return;

        String skirtId = "n" + ids.getAndIncrement();
        nodeIds.put("/Body/Skirt", skirtId);
        body.addOrReplaceChild(skirtId,
                CubeListBuilder.create().texOffs(cream.get("u").getAsInt(), cream.get("v").getAsInt())
                        .addBox(-5.8F, -1.8F, -5.0F, 11.6F, 4.0F, 10.0F)
                        .addBox(-7.0F, 1.4F, -6.2F, 14.0F, 3.5F, 12.4F)
                        .addBox(-8.0F, 4.2F, -7.0F, 16.0F, 2.0F, 14.0F),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        scales.put("/Body/Skirt", new float[]{0.88F, 0.90F, 0.92F});

        String trimId = "n" + ids.getAndIncrement();
        nodeIds.put("/Body/Skirt Trim", trimId);
        body.addOrReplaceChild(trimId,
                CubeListBuilder.create().texOffs(gold.get("u").getAsInt(), gold.get("v").getAsInt())
                        .addBox(-8.25F, 5.5F, -7.2F, 16.5F, 0.9F, 14.4F),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        scales.put("/Body/Skirt Trim", new float[]{0.88F, 0.90F, 0.92F});
    }

    private static int solidAtlasIndex(String atlasKey) {
        return switch (atlasKey) {
            case "Default texture.png|" -> 0;
            case "material|#1B477B" -> 1;
            case "material|#3E8DDA" -> 2;
            case "material|#6B3551" -> 3;
            case "material|#F3A6B7" -> 4;
            case "material|#FFC656" -> 5;
            case "material|#FFE8C0" -> 6;
            case "material|#FFEBC0" -> 7;
            case "material|#FFFFFF" -> 8;
            default -> -1;
        };
    }

    private void addFace(PartDefinition head, JsonObject atlas) {
        // Wide, bright eyes are the most recognizable part of Paimon's expression.
        // Coordinates are in the unscaled head space; the rounded head applies 0.5.
        addFaceCube(head, atlas, "eye_left", "#3E8DDA", -5.5F, 4.4F, 7.12F, 3.8F, 5.0F, 0.24F);
        addFaceCube(head, atlas, "eye_right", "#3E8DDA", 1.7F, 4.4F, 7.12F, 3.8F, 5.0F, 0.24F);
        addFaceCube(head, atlas, "pupil_left", "#1B477B", -4.55F, 5.0F, 7.28F, 1.45F, 3.85F, 0.13F);
        addFaceCube(head, atlas, "pupil_right", "#1B477B", 2.85F, 5.0F, 7.28F, 1.45F, 3.85F, 0.13F);
        addFaceCube(head, atlas, "shine_left", "#FFFFFF", -4.85F, 7.35F, 7.40F, 1.0F, 1.05F, 0.10F);
        addFaceCube(head, atlas, "shine_right", "#FFFFFF", 2.55F, 7.35F, 7.40F, 1.0F, 1.05F, 0.10F);
        addFaceCube(head, atlas, "cheek_left", "#F3A6B7", -6.15F, 3.0F, 7.23F, 1.2F, 0.65F, 0.10F);
        addFaceCube(head, atlas, "cheek_right", "#F3A6B7", 4.95F, 3.0F, 7.23F, 1.2F, 0.65F, 0.10F);
        addFaceCube(head, atlas, "eyelid_left", "#1B477B", -5.5F, 4.30F, 7.48F, 3.8F, 0.42F, 0.14F);
        addFaceCube(head, atlas, "eyelid_right", "#1B477B", 1.7F, 4.30F, 7.48F, 3.8F, 0.42F, 0.14F);
        addFaceCube(head, atlas, "mouth", "#6B3551", -0.55F, 2.45F, 7.24F, 1.1F, 0.48F, 0.10F);
        addFaceCube(head, atlas, "mouth_open", "#6B3551", -0.78F, 1.85F, 7.42F, 1.56F, 1.35F, 0.14F);
        addFaceCube(head, atlas, "mouth_tongue", "#F3A6B7", -0.38F, 1.92F, 7.58F, 0.76F, 0.32F, 0.08F);
    }

    private void addFaceCube(PartDefinition parent, JsonObject atlas, String name, String color,
                             float x, float y, float z, float width, float height, float depth) {
        JsonObject region = atlas.getAsJsonObject("material|" + color);
        if (region == null) return;
        int u = region.get("u").getAsInt();
        int v = region.get("v").getAsInt();
        parent.addOrReplaceChild("face_" + name,
                CubeListBuilder.create().texOffs(u, v).addBox(x, -y - height, z, width, height, depth),
                PartPose.offset(0, 0, 0));
    }

    private void setRestZ(String originalPath, float zRotation) {
        ModelPart modelPart = resolve(originalPath);
        if (modelPart == null) return;
        float[] base = baseRotations.get(originalPath);
        if (base != null) {
            baseRotations.put(originalPath, new float[]{base[0], base[1], zRotation});
            modelPart.zRot = zRotation;
        }
    }

    private ModelPart resolve(String originalPath) {
        ModelPart current = root;
        StringBuilder prefix = new StringBuilder();
        for (String segment : originalPath.split("/")) {
            if (segment.isEmpty()) continue;
            prefix.append('/').append(segment);
            String childId = nodeIds.get(prefix.toString());
            if (childId == null) return null;
            current = current.getChild(childId);
        }
        return current;
    }

    private static String getString(JsonObject object, String key, String fallback) {
        return object.has(key) && !object.get(key).isJsonNull() ? object.get(key).getAsString() : fallback;
    }

    private static float[] vector(JsonArray array, float[] fallback) {
        if (array == null || array.size() < 3) return fallback.clone();
        return new float[]{array.get(0).getAsFloat(), array.get(1).getAsFloat(), array.get(2).getAsFloat()};
    }

    private static float[] vector2(JsonArray array, float[] fallback) {
        if (array == null || array.size() < 2) return fallback.clone();
        return new float[]{array.get(0).getAsFloat(), array.get(1).getAsFloat()};
    }

    private ModelPart part(String originalPath) {
        return parts.get(originalPath);
    }

    public void animate(float age, float headYaw, float headPitch, float speed, String action, float progress) {
        animate(age, headYaw, headPitch, speed, action, progress, false);
    }

    public void animate(float age, float headYaw, float headPitch, float speed,
                        String action, float progress, boolean speaking) {
        // Every frame starts from the imported rest pose. This prevents animation
        // drift and keeps idle motion subtle rather than accumulating rotations.
        for (Map.Entry<String, float[]> entry : baseRotations.entrySet()) {
            ModelPart modelPart = parts.get(entry.getKey());
            float[] base = entry.getValue();
            modelPart.xRot = base[0];
            modelPart.yRot = base[1];
            modelPart.zRot = base[2];
        }

        ModelPart body = part("/Body");
        ModelPart neck = part("/Body/Neck");
        ModelPart head = part(HEAD_PATH);
        ModelPart leftArm = part("/Body/Left Arm");
        ModelPart rightArm = part("/Body/Right Arm");
        ModelPart cape = part("/Body/Capes");
        ModelPart leftCape = part("/Body/Capes/Left");
        ModelPart centerCape = part("/Body/Capes/Center");
        ModelPart rightCape = part("/Body/Capes/Right");
        ModelPart scarf = part("/Body/Scarf");
        ModelPart scarfLayer1 = part("/Body/Scarf/Layer 1");
        ModelPart scarfLayer2 = part("/Body/Scarf/Layer 2");
        ModelPart leftLeg = part("/Left Leg");
        ModelPart rightLeg = part("/Right Leg");

        float idleA = (float) Math.sin(age * 0.035F);
        float idleB = (float) Math.sin(age * 0.071F + 1.2F);
        float breathe = (float) Math.sin(age * 0.022F);
        float flutter = (float) Math.sin(age * 0.105F);
        float movement = Math.max(0.0F, Math.min(1.0F, speed));

        // Blink is brief and infrequent, with a second small variation so it
        // does not look like a mechanical metronome.
        int blinkFrame = Math.floorMod((int) (age + 7.0F * Math.sin(age * 0.0027F)), 176);
        boolean blinking = blinkFrame >= 170 && blinkFrame <= 174;
        boolean yawning = "YAWN".equals(action);
        boolean mouthMoving = yawning || (speaking && Math.floorMod((int) age, 10) < 4);

        setVisible(eyeLeft, !blinking);
        setVisible(eyeRight, !blinking);
        setVisible(pupilLeft, !blinking);
        setVisible(pupilRight, !blinking);
        setVisible(shineLeft, !blinking);
        setVisible(shineRight, !blinking);
        setVisible(eyelidLeft, blinking);
        setVisible(eyelidRight, blinking);
        setVisible(mouthClosed, !mouthMoving);
        setVisible(mouthOpen, mouthMoving);
        setVisible(mouthTongue, yawning);

        if (body != null) {
            float[] base = baseRotations.get("/Body");
            body.y = bodyBaseY + breathe * 0.075F + idleB * 0.035F;
            body.xRot = base[0] + idleA * 0.012F;
            body.yRot = base[1] + idleB * 0.018F;
            body.zRot = base[2] + idleA * (0.020F + movement * 0.012F);
        }

        if (neck != null) {
            float[] base = baseRotations.get("/Body/Neck");
            neck.zRot = base[2] + (float) Math.sin(age * 0.031F + 0.7F) * 0.012F;
        }

        if (head != null) {
            float[] base = baseRotations.get(HEAD_PATH);
            head.yRot = base[1] + headYaw + (float) Math.sin(age * 0.018F) * 0.025F;
            head.xRot = base[0] + headPitch + (float) Math.sin(age * 0.026F + 0.8F) * 0.018F;
            head.zRot = base[2] + (float) Math.sin(age * 0.024F) * 0.022F;
        }

        if (leftArm != null && rightArm != null) {
            float[] leftBase = baseRotations.get("/Body/Left Arm");
            float[] rightBase = baseRotations.get("/Body/Right Arm");
            float armFloat = flutter * 0.035F + idleB * 0.018F;
            leftArm.xRot = leftBase[0] + armFloat;
            rightArm.xRot = rightBase[0] - armFloat;
            leftArm.zRot = leftBase[2] + 0.075F + idleA * 0.035F;
            rightArm.zRot = rightBase[2] - 0.075F - idleA * 0.035F;
        }

        if (cape != null) {
            float[] base = baseRotations.get("/Body/Capes");
            cape.xRot = base[0] + 0.035F + (float) Math.sin(age * 0.048F) * 0.055F;
            cape.yRot = base[1] + idleA * 0.025F;
            cape.zRot = base[2] + idleB * 0.018F;
        }
        if (leftCape != null) {
            float[] base = baseRotations.get("/Body/Capes/Left");
            leftCape.zRot = base[2] + (float) Math.sin(age * 0.052F) * 0.045F;
            leftCape.xRot = base[0] + (float) Math.sin(age * 0.041F + 0.5F) * 0.026F;
        }
        if (centerCape != null) {
            float[] base = baseRotations.get("/Body/Capes/Center");
            centerCape.zRot = base[2] + (float) Math.sin(age * 0.047F + 0.8F) * 0.025F;
        }
        if (rightCape != null) {
            float[] base = baseRotations.get("/Body/Capes/Right");
            rightCape.zRot = base[2] - (float) Math.sin(age * 0.052F + 0.6F) * 0.045F;
            rightCape.xRot = base[0] + (float) Math.sin(age * 0.041F + 1.0F) * 0.026F;
        }

        if (scarf != null) {
            float[] base = baseRotations.get("/Body/Scarf");
            scarf.xRot = base[0] + (float) Math.sin(age * 0.061F) * 0.022F;
            scarf.zRot = base[2] + (float) Math.sin(age * 0.043F + 0.9F) * 0.028F;
        }
        if (scarfLayer1 != null) {
            float[] base = baseRotations.get("/Body/Scarf/Layer 1");
            scarfLayer1.zRot = base[2] + (float) Math.sin(age * 0.058F + 0.4F) * 0.025F;
        }
        if (scarfLayer2 != null) {
            float[] base = baseRotations.get("/Body/Scarf/Layer 2");
            scarfLayer2.zRot = base[2] + (float) Math.sin(age * 0.051F + 1.2F) * 0.022F;
        }

        if (leftLeg != null && rightLeg != null) {
            float[] leftBase = baseRotations.get("/Left Leg");
            float[] rightBase = baseRotations.get("/Right Leg");
            float legSwing = (float) Math.sin(age * 0.078F) * (0.025F + movement * 0.075F);
            leftLeg.xRot = leftBase[0] + legSwing;
            rightLeg.xRot = rightBase[0] - legSwing;
            leftLeg.zRot = leftBase[2] + 0.018F + idleA * 0.012F;
            rightLeg.zRot = rightBase[2] - 0.018F - idleA * 0.012F;
        }

        animateHair(age, movement);

        String mode = action == null ? "IDLE" : action;
        float actionPulse = (float) Math.sin(Math.PI * Math.max(0.0F, Math.min(1.0F, progress)));
        switch (mode) {
            case "PET" -> {
                if (head != null) head.zRot -= 0.11F * actionPulse;
                if (head != null) head.xRot += 0.06F * actionPulse;
                if (rightArm != null) rightArm.zRot += 0.14F * actionPulse;
            }
            case "BOOP" -> {
                if (head != null) head.xRot += 0.22F * actionPulse;
                if (body != null) body.y -= 0.08F * actionPulse;
            }
            case "HURT" -> {
                if (body != null) body.zRot += (float) Math.sin(age * 0.45F) * 0.07F * actionPulse;
                if (head != null) head.xRot += 0.18F * actionPulse;
                if (leftArm != null) leftArm.zRot -= 0.15F * actionPulse;
                if (rightArm != null) rightArm.zRot += 0.15F * actionPulse;
            }
            case "WAVE" -> {
                if (rightArm != null) {
                    rightArm.zRot -= (0.60F + (float) Math.sin(age * 0.28F) * 0.18F) * actionPulse;
                }
            }
            case "DANCE" -> {
                if (body != null) body.zRot += (float) Math.sin(age * 0.16F) * 0.10F * actionPulse;
                if (leftArm != null) leftArm.zRot += (0.32F + (float) Math.sin(age * 0.20F) * 0.18F) * actionPulse;
                if (rightArm != null) rightArm.zRot -= (0.32F + (float) Math.cos(age * 0.20F) * 0.18F) * actionPulse;
                if (leftLeg != null) leftLeg.xRot += (float) Math.sin(age * 0.20F) * 0.18F * actionPulse;
                if (rightLeg != null) rightLeg.xRot -= (float) Math.sin(age * 0.20F) * 0.18F * actionPulse;
            }
            case "SPIN" -> {
                if (body != null) body.yRot += progress * (float) (Math.PI * 2.0D);
                if (leftArm != null) leftArm.zRot += 0.32F * actionPulse;
                if (rightArm != null) rightArm.zRot -= 0.32F * actionPulse;
            }
            case "BORED" -> {
                if (head != null) head.zRot += 0.14F * actionPulse;
                if (leftArm != null) leftArm.xRot += 0.18F * actionPulse;
            }
            case "HUG" -> {
                if (leftArm != null) leftArm.zRot -= 0.38F * actionPulse;
                if (rightArm != null) rightArm.zRot += 0.38F * actionPulse;
                if (head != null) head.xRot += 0.09F * actionPulse;
            }
            case "YAWN" -> {
                if (head != null) {
                    head.xRot += 0.16F * actionPulse;
                    head.zRot += 0.06F * actionPulse;
                }
                if (leftArm != null) leftArm.zRot -= 0.22F * actionPulse;
                if (rightArm != null) rightArm.zRot += 0.22F * actionPulse;
                if (body != null) body.y -= 0.055F * actionPulse;
            }
            case "CURIOUS" -> {
                if (head != null) {
                    head.zRot += 0.20F * actionPulse;
                    head.yRot += (float) Math.sin(age * 0.055F) * 0.085F * actionPulse;
                }
                if (rightArm != null) rightArm.zRot -= 0.16F * actionPulse;
            }
            case "SULK" -> {
                if (head != null) head.xRot += 0.18F * actionPulse;
                if (body != null) body.y -= 0.085F * actionPulse;
                if (leftArm != null) leftArm.xRot += 0.15F * actionPulse;
                if (rightArm != null) rightArm.xRot += 0.15F * actionPulse;
            }
            case "CHEER" -> {
                if (leftArm != null) leftArm.zRot -= (0.62F + (float) Math.sin(age * 0.20F) * 0.10F) * actionPulse;
                if (rightArm != null) rightArm.zRot += (0.62F + (float) Math.cos(age * 0.20F) * 0.10F) * actionPulse;
                if (body != null) body.y += 0.10F * actionPulse;
            }
            default -> { }
        }
    }

    private static void setVisible(ModelPart part, boolean visible) {
        if (part != null) part.visible = visible;
    }

    private void animateHair(float age, float speed) {
        for (Map.Entry<String, ModelPart> entry : parts.entrySet()) {
            String path = entry.getKey();
            if (!path.contains("/Hair/") || path.contains("/#")) continue;

            boolean strand = path.contains("/Pony")
                    || path.endsWith("/R1")
                    || path.endsWith("/R1 (2)")
                    || path.endsWith("/R1 (3)")
                    || path.endsWith("/R2")
                    || path.endsWith("/R2 (2)")
                    || path.endsWith("/L1")
                    || path.endsWith("/L1 (5)")
                    || path.endsWith("/L1 (4)")
                    || path.endsWith("/L2")
                    || path.endsWith("/L2 (2)")
                    || path.endsWith("/B1")
                    || path.endsWith("/B1 (2)")
                    || path.endsWith("/B1 (3)");
            if (!strand) continue;

            ModelPart hairPart = entry.getValue();
            float[] base = baseRotations.get(path);
            if (base == null) continue;

            float phase = (path.hashCode() & 0x7fff) * 0.0007F;
            float amplitude = 0.012F + speed * 0.018F;
            hairPart.xRot = base[0] + (float) Math.sin(age * 0.052F + phase) * amplitude;
            hairPart.zRot = base[2] + (float) Math.cos(age * 0.043F + phase) * amplitude * 0.8F;
        }
    }

    public ModelPart root() {
        return root;
    }
}
