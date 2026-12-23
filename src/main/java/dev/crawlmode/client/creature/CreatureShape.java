package dev.crawlmode.client.creature;

import com.google.gson.Gson;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

public record CreatureShape(List<Integer> sheet, boolean glow, List<Part> parts) {
    private static final Gson GSON = new Gson();

    private record Box(List<Integer> uv, List<Float> from, List<Integer> size, float inflate) {}

    private record Part(String name, String parent, List<Float> pivot, List<Float> turn, List<Box> boxes) {}

    public static CreatureShape read(String id) {
        String path = "/assets/crawlmode/creature/" + id + ".json";
        try (InputStream in = CreatureShape.class.getResourceAsStream(path)) {
            if (in == null) {
                throw new IllegalStateException("Missing " + path);
            }
            return GSON.fromJson(new InputStreamReader(in, StandardCharsets.UTF_8), CreatureShape.class);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public LayerDefinition layer() {
        MeshDefinition mesh = new MeshDefinition();
        Map<String, PartDefinition> built = new HashMap<>();
        for (Part part : parts) {
            CubeListBuilder cubes = CubeListBuilder.create();
            for (Box box : part.boxes()) {
                cubes.texOffs(box.uv().get(0), box.uv().get(1)).addBox(box.from().get(0), box.from().get(1), box.from().get(2),
                        box.size().get(0), box.size().get(1), box.size().get(2), new CubeDeformation(box.inflate()));
            }
            PartDefinition parent = part.parent() == null ? mesh.getRoot() : built.get(part.parent());
            built.put(part.name(), parent.addOrReplaceChild(part.name(), cubes, PartPose.offsetAndRotation(
                    part.pivot().get(0), part.pivot().get(1), part.pivot().get(2), radians(part.turn().get(0)),
                    radians(part.turn().get(1)), radians(part.turn().get(2)))));
        }
        return LayerDefinition.create(mesh, sheet.get(0), sheet.get(1));
    }

    List<String> partNames() {
        return parts.stream().map(Part::name).toList();
    }

    private static float radians(float degrees) {
        return (float) Math.toRadians(degrees);
    }
}
