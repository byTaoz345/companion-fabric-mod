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
        // Mimodel stores positions in a Y-up coordinate system; Minecraft ModelPart uses Y-down.
        position[1] = -position[1];
        float[] rotation = vector(node.getAsJsonArray("rotation"), new float[]{0, 0, 0});
        PartDefinition part = parent.addOrReplaceChild(id, CubeListBuilder.create(),
                PartPose.offsetAndRotation(position[0], position[1], position[2],
                        (float) Math.toRadians(-rotation[0]),
                        (float) Math.toRadians(rotation[1]),
                        (float) Math.toRadians(-rotation[2])));

        if (node.has("scale")) {
            scales.put(path, vector(node.getAsJsonArray("scale"), new float[]{1, 1, 1}));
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

        CubeListBuilder cube = CubeListBuilder.create().texOffs(u, v)
                .addBox(x, y, z, Math.max(width, 0.01F), Math.max(height, 0.01F), depth);

        float[] position = vector(shape.getAsJsonArray("position"), new float[]{0, 0, 0});

        // The source Mimodel scales the skull mesh independently from its Hair group.
        // Several front/top hair cards were therefore left just inside the skull when
        // imported as ModelPart children. Move those cards outside the head shell so
        // the opaque head cube cannot hide their cutout texture.
        if ("plane".equals(type) && path.startsWith(HEAD_PATH + "/Hair")) {
            if (path.equals(HEAD_PATH + "/Hair")) {
                switch (index) {
                    case 0 -> position[2] += 1.15F; // front hair sheet
                    case 2 -> position[1] += 2.65F; // top hair sheet
                    case 3 -> position[0] -= 0.95F; // left-side hair sheet
                    case 5 -> position[2] += 0.25F; // front hair accent
                    default -> { }
                }
            } else if (path.endsWith("/Pony R") || path.endsWith("/Pony F R")) {
                position[2] += 0.25F;
            }
        }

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
        if (shape.has("scale")) {
            scales.put(shapePath, vector(shape.getAsJsonArray("scale"), new float[]{1, 1, 1}));
        }
        return shapePart;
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
        addFaceCube(head, atlas, "eye_left", "#3E8DDA", -5.5F, 4.5F, 8.10F, 3.2F, 4.5F, 0.22F);
        addFaceCube(head, atlas, "eye_right", "#3E8DDA", 2.3F, 4.5F, 8.10F, 3.2F, 4.5F, 0.22F);
        addFaceCube(head, atlas, "pupil_left", "#1B477B", -4.5F, 5.1F, 8.26F, 1.5F, 3.5F, 0.12F);
        addFaceCube(head, atlas, "pupil_right", "#1B477B", 3.3F, 5.1F, 8.26F, 1.5F, 3.5F, 0.12F);
        addFaceCube(head, atlas, "shine_left", "#FFFFFF", -4.8F, 7.2F, 8.42F, 1.0F, 1.0F, 0.1F);
        addFaceCube(head, atlas, "shine_right", "#FFFFFF", 3.0F, 7.2F, 8.42F, 1.0F, 1.0F, 0.1F);
        addFaceCube(head, atlas, "cheek_left", "#F3A6B7", -6.0F, 3.0F, 8.24F, 1.1F, 0.65F, 0.1F);
        addFaceCube(head, atlas, "cheek_right", "#F3A6B7", 5.0F, 3.0F, 8.24F, 1.1F, 0.65F, 0.1F);
        addFaceCube(head, atlas, "eyelid_left", "#1B477B", -5.5F, 4.45F, 8.48F, 3.2F, 0.42F, 0.16F);
        addFaceCube(head, atlas, "eyelid_right", "#1B477B", 2.3F, 4.45F, 8.48F, 3.2F, 0.42F, 0.16F);
        addFaceCube(head, atlas, "mouth", "#6B3551", -0.45F, 2.9F, 8.25F, 0.9F, 0.4F, 0.1F);
        addFaceCube(head, atlas, "mouth_open", "#6B3551", -0.72F, 2.25F, 8.42F, 1.44F, 1.35F, 0.14F);
        addFaceCube(head, atlas, "mouth_tongue", "#F3A6B7", -0.36F, 2.28F, 8.58F, 0.72F, 0.32F, 0.08F);
    }

    private void addFaceCube(PartDefinition parent, JsonObject atlas, String name, String color,
                             float x, float y, float z, float width, float height, float depth) {
        JsonObject region = atlas.getAsJsonObject("material|" + color);
        if (region == null) return;
        int u = region.get("u").getAsInt();
        int v = region.get("v").getAsInt();
        // These coordinates are already expressed in the unscaled head space.
        // The Head ModelPart applies its 0.5 scale to geometry and facial overlays together.
        parent.addOrReplaceChild("face_" + name,
                // Face coordinates are specified in the original Y-up head space.
                CubeListBuilder.create().texOffs(u, v).addBox(x, -y - height, z, width, height, depth),
                PartPose.offset(0, 0, 0));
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
        for (Map.Entry<String, float[]> entry : baseRotations.entrySet()) {
            ModelPart part = parts.get(entry.getKey());
            float[] base = entry.getValue();
            part.xRot = base[0];
            part.yRot = base[1];
            part.zRot = base[2];
        }

        ModelPart body = part("/Body");
        ModelPart head = part(HEAD_PATH);
        ModelPart leftArm = part("/Body/Left Arm");
        ModelPart rightArm = part("/Body/Right Arm");
        ModelPart cape = part("/Body/Capes");
        ModelPart leftCape = part("/Body/Capes/Left");
        ModelPart rightCape = part("/Body/Capes/Right");
        ModelPart scarf = part("/Body/Scarf");
        ModelPart leftLeg = part("/Left Leg");
        ModelPart rightLeg = part("/Right Leg");

        float bob = (float) Math.sin(age * 0.105F) * 0.31F;
        float sway = (float) Math.sin(age * 0.068F);
        float flutter = (float) Math.sin(age * 0.19F);
        int blinkFrame = Math.floorMod((int) (age + 8.0F * Math.sin(age * 0.003F)), 148);
        boolean blinking = blinkFrame >= 142 || (blinkFrame >= 116 && blinkFrame <= 118);
        boolean yawning = "YAWN".equals(action);
        boolean mouthMoving = yawning || (speaking && Math.floorMod((int) age, 9) < 5);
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
            body.y = bodyBaseY + bob;
            body.zRot = base[2] + sway * (0.052F + speed * 0.10F);
            body.yRot = base[1] + (float) Math.sin(age * 0.045F) * 0.04F;
        }
        if (head != null) {
            float[] base = baseRotations.get(HEAD_PATH);
            head.yRot = base[1] + headYaw + (float) Math.sin(age * 0.06F) * 0.035F;
            head.xRot = base[0] + headPitch + (float) Math.sin(age * 0.08F) * 0.025F;
            head.zRot = base[2] + (float) Math.sin(age * 0.037F) * 0.052F;
        }
        if (leftArm != null && rightArm != null) {
            float[] l = baseRotations.get("/Body/Left Arm");
            float[] r = baseRotations.get("/Body/Right Arm");
            leftArm.xRot = l[0] + flutter * 0.10F;
            rightArm.xRot = r[0] - flutter * 0.10F;
            leftArm.zRot = l[2] + 0.10F + flutter * 0.045F;
            rightArm.zRot = r[2] - 0.10F - flutter * 0.045F;
        }
        if (cape != null) {
            float[] base = baseRotations.get("/Body/Capes");
            cape.xRot = base[0] + 0.17F + (float) Math.sin(age * 0.13F) * 0.13F;
            cape.yRot = base[1] + sway * 0.06F;
        }
        if (leftCape != null) leftCape.zRot += (float) Math.sin(age * 0.09F) * 0.17F;
        if (rightCape != null) rightCape.zRot -= (float) Math.sin(age * 0.09F + 0.8F) * 0.17F;
        if (scarf != null) {
            scarf.zRot += (float) Math.sin(age * 0.14F) * 0.065F;
            scarf.xRot += (float) Math.cos(age * 0.10F) * 0.035F;
        }
        if (leftLeg != null) leftLeg.xRot += (float) Math.sin(age * 0.21F) * (0.05F + speed * 0.45F);
        if (rightLeg != null) rightLeg.xRot -= (float) Math.sin(age * 0.21F) * (0.05F + speed * 0.45F);

        animateHair(age, speed);
        String mode = action == null ? "IDLE" : action;
        float actionPulse = (float) Math.sin(Math.PI * Math.max(0.0F, Math.min(1.0F, progress)));
        switch (mode) {
            case "PET" -> {
                if (head != null) head.zRot -= 0.16F * actionPulse;
                if (leftArm != null) leftArm.zRot -= 0.10F * actionPulse;
                if (rightArm != null) rightArm.zRot += 0.24F * actionPulse;
            }
            case "BOOP" -> {
                if (head != null) head.xRot += 0.28F * actionPulse;
                if (body != null) body.y -= 0.16F * actionPulse;
            }
            case "HURT" -> {
                if (body != null) body.zRot += (float) Math.sin(age * 0.9F) * 0.12F * actionPulse;
                if (head != null) head.xRot += 0.28F * actionPulse;
                if (leftArm != null) leftArm.zRot -= 0.22F * actionPulse;
                if (rightArm != null) rightArm.zRot += 0.22F * actionPulse;
            }
            case "WAVE" -> {
                if (rightArm != null) rightArm.zRot -= (0.65F + (float) Math.sin(age * 0.48F) * 0.24F) * actionPulse;
            }
            case "DANCE" -> {
                if (body != null) body.zRot += (float) Math.sin(age * 0.27F) * 0.18F * actionPulse;
                if (leftArm != null) leftArm.zRot += (0.42F + (float) Math.sin(age * 0.32F) * 0.3F) * actionPulse;
                if (rightArm != null) rightArm.zRot -= (0.42F + (float) Math.cos(age * 0.32F) * 0.3F) * actionPulse;
                if (leftLeg != null) leftLeg.xRot += (float) Math.sin(age * 0.33F) * 0.35F * actionPulse;
                if (rightLeg != null) rightLeg.xRot -= (float) Math.sin(age * 0.33F) * 0.35F * actionPulse;
            }
            case "SPIN" -> {
                if (body != null) {
                    body.yRot += progress * (float) (Math.PI * 2.0D);
                    body.y += (float) Math.abs(Math.sin(age * 0.32F)) * 0.20F * actionPulse;
                }
                if (leftArm != null) leftArm.zRot += 0.5F * actionPulse;
                if (rightArm != null) rightArm.zRot -= 0.5F * actionPulse;
            }
            case "BORED" -> {
                if (head != null) head.zRot += 0.18F * actionPulse;
                if (leftArm != null) leftArm.xRot += 0.28F * actionPulse;
            }
            case "HUG" -> {
                if (leftArm != null) leftArm.zRot -= 0.48F * actionPulse;
                if (rightArm != null) rightArm.zRot += 0.48F * actionPulse;
                if (head != null) head.xRot += 0.12F * actionPulse;
            }
            case "YAWN" -> {
                if (head != null) {
                    head.xRot += 0.20F * actionPulse;
                    head.zRot += 0.08F * actionPulse;
                }
                if (leftArm != null) leftArm.zRot -= 0.30F * actionPulse;
                if (rightArm != null) rightArm.zRot += 0.30F * actionPulse;
                if (body != null) body.y -= 0.09F * actionPulse;
            }
            case "CURIOUS" -> {
                if (head != null) {
                    head.zRot += 0.24F * actionPulse;
                    head.yRot += (float) Math.sin(age * 0.10F) * 0.12F * actionPulse;
                }
                if (rightArm != null) rightArm.zRot -= 0.22F * actionPulse;
            }
            case "SULK" -> {
                if (head != null) head.xRot += 0.24F * actionPulse;
                if (body != null) body.y -= 0.13F * actionPulse;
                if (leftArm != null) leftArm.xRot += 0.20F * actionPulse;
                if (rightArm != null) rightArm.xRot += 0.20F * actionPulse;
            }
            case "CHEER" -> {
                if (leftArm != null) leftArm.zRot -= (0.72F + (float) Math.sin(age * 0.32F) * 0.12F) * actionPulse;
                if (rightArm != null) rightArm.zRot += (0.72F + (float) Math.cos(age * 0.32F) * 0.12F) * actionPulse;
                if (body != null) body.y += 0.18F * actionPulse;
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
            if (!path.contains("/Hair/")) continue;
            ModelPart part = entry.getValue();
            float phase = (path.hashCode() & 0x7fff) * 0.0007F;
            float amount = 0.030F + speed * 0.080F;
            part.xRot += (float) Math.sin(age * 0.17F + phase) * amount;
            part.zRot += (float) Math.cos(age * 0.12F + phase) * amount * 0.65F;
        }
    }

    public ModelPart root() {
        return root;
    }
}
