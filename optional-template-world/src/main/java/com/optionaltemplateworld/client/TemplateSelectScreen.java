package com.optionaltemplateworld.client;

import com.optionaltemplateworld.TemplateManager;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ObjectSelectionList;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Opened by the "Customize" button: lets the player pick which zip in the templates folder to copy. */
public class TemplateSelectScreen extends Screen {
    private final Screen parent;
    private TemplateList list;
    private Button doneButton;

    public TemplateSelectScreen(Screen parent) {
        super(Component.translatable("optionaltemplateworld.screen.title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        String previous = list != null && list.getSelected() != null ? list.getSelected().fileName : TemplateManager.getEffectiveSelection();
        list = addRenderableWidget(new TemplateList(minecraft, width, height, 32, height - 64, previous));

        int y = height - 52;
        addRenderableWidget(Button.builder(Component.translatable("optionaltemplateworld.screen.open_folder"),
                b -> Util.getPlatform().openFile(TemplateManager.templateFolder().toFile())).bounds(width / 2 - 154, y, 150, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("optionaltemplateworld.screen.refresh"),
                b -> rebuildWidgets()).bounds(width / 2 + 4, y, 150, 20).build());
        doneButton = addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, b -> {
            TemplateEntry sel = list.getSelected();
            if (sel != null) TemplateManager.setSelected(sel.fileName);
            onClose();
        }).bounds(width / 2 - 154, y + 24, 150, 20).build());
        addRenderableWidget(Button.builder(CommonComponents.GUI_CANCEL, b -> onClose())
                .bounds(width / 2 + 4, y + 24, 150, 20).build());
        updateButtons();
    }

    private void updateButtons() {
        if (doneButton != null) doneButton.active = list.getSelected() != null;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g);
        super.render(g, mouseX, mouseY, partialTick);
        g.drawCenteredString(font, title, width / 2, 8, 0xFFFFFF);
        g.drawCenteredString(font, Component.translatable("optionaltemplateworld.screen.folder",
                TemplateManager.templateFolder().toString()).withStyle(ChatFormatting.GRAY), width / 2, 20, 0xFFFFFF);
        if (list.children().isEmpty()) {
            g.drawCenteredString(font, Component.translatable("optionaltemplateworld.screen.empty"), width / 2, height / 2 - 20, 0xFF5555);
        }
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }

    class TemplateList extends ObjectSelectionList<TemplateEntry> {
        TemplateList(Minecraft mc, int width, int height, int top, int bottom, @Nullable String selected) {
            super(mc, width, height, top, bottom, 18);
            List<String> templates = TemplateManager.listTemplates();
            for (String t : templates) {
                TemplateEntry e = new TemplateEntry(t);
                addEntry(e);
                if (t.equals(selected)) setSelected(e);
            }
        }

        @Override
        public void setSelected(@Nullable TemplateEntry entry) {
            super.setSelected(entry);
            updateButtons();
        }

        @Override
        public int getRowWidth() {
            return 260;
        }
    }

    class TemplateEntry extends ObjectSelectionList.Entry<TemplateEntry> {
        final String fileName;
        private final Component label;

        TemplateEntry(String fileName) {
            this.fileName = fileName;
            this.label = Component.literal(TemplateManager.displayName(fileName));
        }

        @Override
        public void render(GuiGraphics g, int index, int top, int left, int width, int height,
                           int mouseX, int mouseY, boolean hovering, float partialTick) {
            g.drawCenteredString(font, label, left + width / 2, top + 4, 0xFFFFFF);
        }

        @Override
        public boolean mouseClicked(double mouseX, double mouseY, int button) {
            list.setSelected(this);
            return true;
        }

        @Override
        public Component getNarration() {
            return Component.translatable("narrator.select", label);
        }
    }
}
