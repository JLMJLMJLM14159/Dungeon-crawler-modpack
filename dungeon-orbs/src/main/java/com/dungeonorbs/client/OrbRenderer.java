package com.dungeonorbs.client;

import com.dungeonorbs.DungeonOrbs;
import com.dungeonorbs.OrbEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/** Drawn like an XP orb: a glowing sprite that always faces you, tinted red, blue or gold. */
@Mod.EventBusSubscriber(modid = DungeonOrbs.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class OrbRenderer extends EntityRenderer<OrbEntity> {
    private static final ResourceLocation TEXTURE = new ResourceLocation(DungeonOrbs.MOD_ID, "textures/entity/orb.png");
    private static final RenderType TYPE = RenderType.itemEntityTranslucentCull(TEXTURE);

    public OrbRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        shadowRadius = 0.15F;
        shadowStrength = 0.5F;
    }

    @SubscribeEvent
    public static void register(EntityRenderersEvent.RegisterRenderers e) {
        e.registerEntityRenderer(DungeonOrbs.ORB.get(), OrbRenderer::new);
    }

    @Override
    protected int getBlockLightLevel(OrbEntity e, net.minecraft.core.BlockPos pos) {
        return 15;
    }

    @Override
    public void render(OrbEntity e, float yaw, float partial, PoseStack ps, MultiBufferSource buffers, int light) {
        int rgb = switch (e.kind()) {
            case HEALTH -> 0xFF4040;
            case MANA -> 0x4080FF;
            case BUFF -> 0xFFC830;
        };
        int r = rgb >> 16 & 255, g = rgb >> 8 & 255, b = rgb & 255;
        float t = e.tickCount + partial;
        ps.pushPose();
        ps.translate(0.0F, 0.1F + Mth.sin(t / 8.0F) * 0.05F, 0.0F);
        ps.mulPose(entityRenderDispatcher.cameraOrientation());
        ps.mulPose(Axis.YP.rotationDegrees(180.0F));
        float s = 0.4F + Mth.sin(t / 5.0F) * 0.03F;
        ps.scale(s, s, s);
        VertexConsumer vc = buffers.getBuffer(TYPE);
        PoseStack.Pose pose = ps.last();
        vertex(vc, pose.pose(), pose.normal(), -0.5F, -0.25F, r, g, b, 0, 1);
        vertex(vc, pose.pose(), pose.normal(), 0.5F, -0.25F, r, g, b, 1, 1);
        vertex(vc, pose.pose(), pose.normal(), 0.5F, 0.75F, r, g, b, 1, 0);
        vertex(vc, pose.pose(), pose.normal(), -0.5F, 0.75F, r, g, b, 0, 0);
        ps.popPose();
        super.render(e, yaw, partial, ps, buffers, light);
    }

    private static void vertex(VertexConsumer vc, Matrix4f m, Matrix3f n, float x, float y, int r, int g, int b, float u, float v) {
        vc.vertex(m, x, y, 0.0F).color(r, g, b, 230).uv(u, v).overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(LightTexture.FULL_BRIGHT).normal(n, 0.0F, 1.0F, 0.0F).endVertex();
    }

    @Override
    public ResourceLocation getTextureLocation(OrbEntity e) {
        return TEXTURE;
    }
}
