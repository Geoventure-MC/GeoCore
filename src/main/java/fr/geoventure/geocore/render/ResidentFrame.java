package fr.geoventure.geocore.render;

//? if neoforge && >=26.3 {
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import com.mojang.renderpearl.api.vertex.VertexFormat;
import fr.geoventure.geocore.Ids;
import fr.geoventure.geocore.render.gem.Surface;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.MappableRingBuffer;
import net.minecraft.client.renderer.rendertype.TextureTransform;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.client.event.FrameGraphSetupEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.jspecify.annotations.Nullable;

/**
 * The 26.3 half of {@link StaticMeshes}: 26.3 runs custom geometry while the level's frame is <i>prepared</i>, before
 * the main target is cleared, so a resident mesh cannot be drawn from there. Its pose is recorded instead, and every
 * use of one mesh with one surface becomes one instanced draw inside the main pass.
 *
 * <p>The three steps hang on NeoForge events and need no mixin. {@code SubmitCustomGeometryEvent} is posted last before
 * the level's features are prepared, and only for the level: the queue opens there, so a hand, a GUI item or a
 * picture-in-picture, which prepare frames of their own, keep the immediate path. {@code FrameGraphSetupEvent} follows
 * the preparation and precedes every pass: the queue closes and is uploaded. {@code AfterOpaqueBlocks} hands over the
 * open main pass: it is drawn there, ahead of the immediate features, so a decal or an equal-depth glint submitted over
 * a resident body still lands on top of it.
 */
final class ResidentFrame {

    /** Bytes of one instance; the layout is {@link #INSTANCE}'s. */
    private static final int STRIDE = 100;
    private static final VertexFormat INSTANCE = VertexFormat.builder(1)
            .addAttribute("PoseX", GpuFormat.RGBA32_FLOAT)
            .addAttribute("PoseY", GpuFormat.RGBA32_FLOAT)
            .addAttribute("PoseZ", GpuFormat.RGBA32_FLOAT)
            .addAttribute("NormalX", GpuFormat.RGB32_FLOAT)
            .addAttribute("NormalY", GpuFormat.RGB32_FLOAT)
            .addAttribute("NormalZ", GpuFormat.RGB32_FLOAT)
            .addAttribute("MeshColor", GpuFormat.RGBA8_UNORM)
            .addAttribute("MeshCoords", GpuFormat.RGBA16_SINT)
            .addAttribute("MeshNormalise", GpuFormat.R32_FLOAT)
            .build();

    /** Every instance of one mesh under one surface this frame. */
    private static final class Batch {
        final StaticMeshes.Mesh mesh;
        final List<Instance> instances = new ArrayList<>();
        int first;

        Batch(StaticMeshes.Mesh mesh) {
            this.mesh = mesh;
        }
    }

    private record Instance(Matrix4f pose, Matrix3f normal, boolean normalise, int light, int overlay, int color) {}

    /** Meshes in submission order under their surface, so a coplanar part drawn later stays the later one. */
    private static final class Skin {
        final Map<StaticMeshes.Mesh, Batch> batches = new LinkedHashMap<>();
        @Nullable GpuTextureView view;
        @Nullable GpuSampler sampler;
    }

    private static final Map<Surface, Skin> QUEUE = new LinkedHashMap<>();
    private static final Vector4f WHITE = new Vector4f(1F, 1F, 1F, 1F);
    private static final Vector3f NO_OFFSET = new Vector3f();
    private static boolean installed;
    private static boolean open;
    private static boolean uploaded;
    private static int queued;
    private static @Nullable Matrix4f modelView;
    private static @Nullable GpuBufferSlice transforms;
    private static @Nullable MappableRingBuffer ring;
    private static @Nullable GpuBuffer instances;
    private static @Nullable RenderPipeline culled;
    private static @Nullable RenderPipeline unculled;
    private static @Nullable VertexFormat meshFormat;
    /** Instanced draws since the client started, for the harness query. */
    static long drawCalls;

    private ResidentFrame() {}

    static void install() {
        if (installed) return;
        installed = true;
        NeoForge.EVENT_BUS.addListener((SubmitCustomGeometryEvent event) -> {
            clear();
            open = true;
        });
        NeoForge.EVENT_BUS.addListener((FrameGraphSetupEvent event) -> {
            open = false;
            if (queued > 0) StaticMeshes.guard("upload of resident instances", ResidentFrame::upload);
        });
        NeoForge.EVENT_BUS.addListener((RenderLevelStageEvent.AfterOpaqueBlocks event) -> {
            if (uploaded) StaticMeshes.guard("draw of resident instances", () -> draw(event.getRenderPass()));
            clear();
        });
    }

    /** Whether the level's own frame is being prepared now, the only time a mesh may be queued. */
    static boolean open() {
        return open;
    }

    static void clear() {
        QUEUE.clear();
        queued = 0;
        open = false;
        uploaded = false;
        modelView = null;
        transforms = null;
    }

    static void add(PoseStack.Pose pose, StaticMeshes.Mesh mesh, VertexFormat format, Surface surface, boolean normalise,
                    int light, int overlay, int color) {
        meshFormat = format;
        if (modelView == null) modelView = new Matrix4f(RenderSystem.getModelViewMatrixCopy());
        QUEUE.computeIfAbsent(surface, key -> new Skin()).batches.computeIfAbsent(mesh, Batch::new).instances
                .add(new Instance(new Matrix4f(pose.pose()), new Matrix3f(pose.normal()), normalise, light, overlay, color));
        queued++;
    }

    private static void upload() {
        int bytes = queued * STRIDE;
        if (ring == null || ring.size() < bytes) {
            if (ring != null) ring.close();
            ring = new MappableRingBuffer(() -> "GeoCore resident instances",
                    GpuBuffer.USAGE_VERTEX | GpuBuffer.USAGE_MAP_WRITE, Math.max(bytes / 2 * 3, 256 * STRIDE));
        } else {
            ring.rotate();
        }
        instances = ring.currentBuffer();
        int most = 0;
        int next = 0;
        try (GpuBufferSlice.MappedView mapped = instances.map(0, bytes, false, true)) {
            ByteBuffer out = mapped.data();
            for (Map.Entry<Surface, Skin> entry : QUEUE.entrySet()) {
                Skin skin = entry.getValue();
                Identifier texture = Ids.parse(entry.getKey().texture());
                // A texture's first use uploads it, which an open pass refuses.
                skin.view = TextureHandles.view(texture);
                skin.sampler = TextureHandles.sampler(texture);
                for (Batch batch : skin.batches.values()) {
                    batch.first = next;
                    next += batch.instances.size();
                    most = Math.max(most, batch.mesh.vertices / 4 * 6);
                    for (Instance instance : batch.instances) write(out, instance);
                }
            }
        }
        RenderSystem.getSequentialBuffer(PrimitiveTopology.QUADS).getBuffer(most);
        transforms = RenderSystem.getDynamicUniforms().writeTransform(modelView, WHITE, NO_OFFSET,
                TextureTransform.DEFAULT_TEXTURING.createMatrix());
        uploaded = true;
    }

    private static void write(ByteBuffer out, Instance instance) {
        Matrix4f pose = instance.pose;
        out.putFloat(pose.m00()).putFloat(pose.m10()).putFloat(pose.m20()).putFloat(pose.m30());
        out.putFloat(pose.m01()).putFloat(pose.m11()).putFloat(pose.m21()).putFloat(pose.m31());
        out.putFloat(pose.m02()).putFloat(pose.m12()).putFloat(pose.m22()).putFloat(pose.m32());
        Matrix3f normal = instance.normal;
        out.putFloat(normal.m00()).putFloat(normal.m01()).putFloat(normal.m02());
        out.putFloat(normal.m10()).putFloat(normal.m11()).putFloat(normal.m12());
        out.putFloat(normal.m20()).putFloat(normal.m21()).putFloat(normal.m22());
        int color = instance.color;
        out.put((byte) (color >> 16)).put((byte) (color >> 8)).put((byte) color).put((byte) (color >>> 24));
        out.putShort((short) instance.light).putShort((short) (instance.light >> 16));
        out.putShort((short) instance.overlay).putShort((short) (instance.overlay >> 16));
        out.putFloat(instance.normalise ? 1F : 0F);
    }

    private static void draw(RenderPass pass) {
        Minecraft minecraft = Minecraft.getInstance();
        GpuSampler linear = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
        RenderSystem.AutoStorageIndexBuffer indices = RenderSystem.getSequentialBuffer(PrimitiveTopology.QUADS);
        for (Map.Entry<Surface, Skin> entry : QUEUE.entrySet()) {
            Skin skin = entry.getValue();
            Passes.pipeline(pass, pipeline(entry.getKey().blend() != Surface.Blend.CUTOUT_NO_CULL));
            pass.setUniform("DynamicTransforms", transforms);
            Passes.texture(pass, "Sampler0", skin.view, skin.sampler);
            Passes.texture(pass, "Sampler1", minecraft.gameRenderer.overlayTexture().getTextureView(), linear);
            Passes.texture(pass, "Sampler2", minecraft.gameRenderer.lightmap(), linear);
            pass.setVertexBuffer(1, instances.slice());
            for (Batch batch : skin.batches.values()) {
                int count = batch.mesh.vertices / 4 * 6;
                pass.setIndexBuffer(indices.getBuffer(count), indices.type());
                pass.setVertexBuffer(0, batch.mesh.buffer.slice());
                pass.drawIndexed(count, batch.instances.size(), 0, 0, batch.first);
                drawCalls++;
            }
        }
        pass.setVertexBuffer(1, null);
    }

    /** Vanilla's entity cutout pipeline with this vertex stage; a vanilla one that no longer matches is not imitated. */
    private static RenderPipeline pipeline(boolean cull) {
        RenderPipeline known = cull ? culled : unculled;
        if (known != null) return known;
        RenderPipeline vanilla = cull ? VanillaPipelines.ENTITY_CUTOUT_CULL : VanillaPipelines.ENTITY_CUTOUT_NO_CULL;
        RenderPipeline.Builder builder = RenderPipeline.builder(VanillaPipelines.MATRICES_FOG_LIGHT_DIR_SNIPPET)
                .withLocation(Ids.of("geocore", cull ? "pipeline/resident_entity_cutout_cull" : "pipeline/resident_entity_cutout"))
                .withVertexShader(Ids.of("geocore", "core/resident_mesh"))
                .withFragmentShader("core/entity")
                .withBindGroupLayout(BindGroupLayouts.SAMPLER0)
                .withBindGroupLayout(BindGroupLayouts.SAMPLER2)
                .withBindGroupLayout(BindGroupLayouts.SAMPLER1)
                .withShaderDefine("ALPHA_CUTOUT", 0.1F)
                .withVertexBinding(0, meshFormat)
                .withVertexBinding(1, INSTANCE)
                .withPrimitiveTopology(PrimitiveTopology.QUADS)
                .withCull(cull);
        if (!cull) builder.withShaderDefine("PER_FACE_LIGHTING");
        RenderPipeline built = PipelineStates.opaque(
                PipelineStates.depth(builder, PipelineStates.Depth.LESS_OR_EQUAL, true)).build();
        same("fragment shader", PipelineStates.fragmentShader(built), PipelineStates.fragmentShader(vanilla));
        same("vertex shader", Identifier.withDefaultNamespace("core/entity"), PipelineStates.vertexShader(vanilla));
        same("defines", built.getShaderDefines(), vanilla.getShaderDefines());
        same("culling", built.isCull(), vanilla.isCull());
        same("colour targets", PipelineStates.colorTargets(built), PipelineStates.colorTargets(vanilla));
        same("depth", built.getDepthStencilState(), vanilla.getDepthStencilState());
        same("polygon mode", built.getPolygonMode(), vanilla.getPolygonMode());
        same("samplers", PipelineStates.samplers(built), PipelineStates.samplers(vanilla));
        same("topology", built.getPrimitiveTopology(), vanilla.getPrimitiveTopology());
        built = WorldPipelines.add(built);
        if (cull) culled = built;
        else unculled = built;
        return built;
    }

    private static void same(String what, @Nullable Object ours, @Nullable Object vanilla) {
        if (java.util.Objects.equals(ours, vanilla)) return;
        throw new IllegalStateException("vanilla's entity cutout pipeline changed, " + what + ": " + vanilla + " instead of " + ours);
    }
}
//?}
