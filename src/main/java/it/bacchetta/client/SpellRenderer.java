package it.bacchetta.client;

import it.bacchetta.entity.SpellProjectileEntity;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;

/** L'incantesimo è fatto solo di particelle (inviate dal server): niente modello da disegnare. */
public class SpellRenderer extends EntityRenderer<SpellProjectileEntity> {
    public SpellRenderer(EntityRendererFactory.Context ctx) {
        super(ctx);
    }

    @Override
    public Identifier getTexture(SpellProjectileEntity entity) {
        return new Identifier("textures/misc/white.png");
    }

    @Override
    public void render(SpellProjectileEntity entity, float yaw, float tickDelta, MatrixStack matrices,
                       VertexConsumerProvider vertexConsumers, int light) {
        // niente
    }
}
