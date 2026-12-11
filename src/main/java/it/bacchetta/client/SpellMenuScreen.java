package it.bacchetta.client;

import it.bacchetta.BacchettaMod;
import it.bacchetta.spell.Spell;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.tooltip.Tooltip;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

public class SpellMenuScreen extends Screen {
    private static final int COLS = 3;
    private static final int ROWS = 8;
    private static final int PER_PAGE = COLS * ROWS;
    private int page = 0;

    public SpellMenuScreen() {
        super(Text.literal("Incantesimi").formatted(Formatting.BOLD));
    }

    @Override
    protected void init() {
        Spell[] all = Spell.values();
        int pages = (all.length + PER_PAGE - 1) / PER_PAGE;
        int bw = 140, bh = 20, gap = 4;
        int totalW = COLS * bw + (COLS - 1) * gap;
        int x0 = (this.width - totalW) / 2;
        int y0 = 34;

        for (int i = 0; i < PER_PAGE; i++) {
            int idx = page * PER_PAGE + i;
            if (idx >= all.length) break;
            Spell s = all[idx];
            int cx = i % COLS;
            int cy = i / COLS;
            this.addDrawableChild(ButtonWidget.builder(
                            Text.literal(s.displayName).formatted(s.color),
                            b -> choose(s.ordinal()))
                    .dimensions(x0 + cx * (bw + gap), y0 + cy * (bh + gap), bw, bh)
                    .tooltip(Tooltip.of(Text.literal(s.description)))
                    .build());
        }

        int by = y0 + ROWS * (bh + gap) + 6;
        ButtonWidget prev = ButtonWidget.builder(Text.literal("<"), b -> {
            page--;
            this.clearAndInit();
        }).dimensions(this.width / 2 - 70, by, 40, 20).build();
        prev.active = page > 0;
        this.addDrawableChild(prev);

        ButtonWidget next = ButtonWidget.builder(Text.literal(">"), b -> {
            page++;
            this.clearAndInit();
        }).dimensions(this.width / 2 + 30, by, 40, 20).build();
        next.active = page < pages - 1;
        this.addDrawableChild(next);
    }

    private void choose(int index) {
        PacketByteBuf buf = PacketByteBufs.create();
        buf.writeInt(index);
        ClientPlayNetworking.send(BacchettaMod.SPELL_PACKET, buf);
        this.close();
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        this.renderBackground(ctx);
        ctx.drawCenteredTextWithShadow(this.textRenderer, this.title, this.width / 2, 14, 0xFFFFFF);
        super.render(ctx, mouseX, mouseY, delta);
    }
}
