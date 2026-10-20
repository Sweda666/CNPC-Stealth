package cn.cnpcstealth.client;

import cn.cnpcstealth.config.StealthSettings;
import cn.cnpcstealth.config.SearchBehavior;
import cn.cnpcstealth.config.DetectedBehavior;
import cn.cnpcstealth.config.PreAlertBehavior;
import cn.cnpcstealth.config.VigilanceSettings;
import cn.cnpcstealth.config.HearingSettings;
import cn.cnpcstealth.config.HearingFilters;
import cn.cnpcstealth.config.HearingSettings.Option;
import cn.cnpcstealth.config.DialogueSettings;
import cn.cnpcstealth.network.*;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.client.resources.I18n;
import noppes.npcs.client.gui.util.*;
import noppes.npcs.entity.EntityNPCInterface;
import java.util.ArrayList;
import java.util.List;
import java.util.EnumMap;
import java.util.Map;

/** Native CNPC child page: preserves the AI editor and its unsaved settings. */
public final class StealthEditor extends CompactPage implements ITextfieldListener, ISubGuiListener {
    private static final String[] TAB_KEYS = {"cnpcstealth.tab.ai", "cnpcstealth.tab.vigilance",
        "cnpcstealth.hearing.title", "cnpcstealth.tab.lines", "cnpcstealth.tab.icons"};
    private static final int PANEL_TOP = 24;
    private static final int PANEL_CORNER = 8;
    private static final int PANEL_TEXTURE_BOTTOM = 217;
    private static final int HEARING_OPTION = 6200;
    private final Map<Option, String> hearingValues = new EnumMap<>(Option.class);
    private HearingFilters hearingFilters;
    private final List<Option> visibleHearingFields = new ArrayList<>();
    private DialogueSettings dialogues = new DialogueSettings(new net.minecraft.nbt.NBTTagCompound());
    private boolean loadingSnapshot;
    private Hint hoveredHint;
    private long hintSince;
    private final EntityNPCInterface editedNpc;
    private final String[] stageLines = new String[StealthSettings.STAGE_LINE_COUNT];
    private final String[] stageSounds = new String[StealthSettings.STAGE_LINE_COUNT];
    private boolean enabled, received, editable, pending;
    private boolean ignoreFriendlyPlayers, ignoreNeutralPlayers;
    private boolean showAwarenessIcon = true;
    private boolean hideIconInCombat = true;
    private String iconSize = "16", iconOffset = "12";
    private int page;
    private SearchBehavior searchBehavior = SearchBehavior.LOOK_AROUND;
    private boolean callCompanionsOnSearch;
    private DetectedBehavior detectedBehavior = DetectedBehavior.NONE;
    private String companionCallRadius = "16";
    private boolean vigilanceEnabled, vigilanceCallCompanions;
    private SearchBehavior vigilanceBehavior = SearchBehavior.LOOK_AROUND;
    private String vigilanceMultiplier = "2", vigilanceDuration = "30", vigilanceCooldown = "60";
    private PreAlertBehavior preAlertBehavior = PreAlertBehavior.NONE;
    private String distance = "16", angle = "90", speed = "25";
    private String alertPoints = "35", detectedPoints = "100";
    private String stationaryMultiplier = "0.15", sneakingMultiplier = "0.35";
    private String walkingMultiplier = "1", sprintingMultiplier = "40";
    private String status = "cnpcstealth.loading";
    private final List<Hint> hints = new ArrayList<>();

    public StealthEditor(EntityNPCInterface npc) {
        editedNpc = npc;
        loadHearing(HearingSettings.defaults());
        for (int i = 0; i < stageLines.length; i++) { stageLines[i] = ""; stageSounds[i] = ""; }
        xSize = 440; ySize = 320;
        title = "";
        closeOnEsc = true;
        StealthNetwork.CHANNEL.sendToServer(new EditPacket(npc, null));
    }
    @Override
    public void initGui() {
        capture();
        xSize = Math.max(200, width - 16);
        ySize = Math.min(320, Math.max(140, height - 8));
        super.initGui();
        visibleHearingFields.clear();
        hints.clear();
        hoveredHint = null;
        String[] tabLabels = new String[TAB_KEYS.length];
        int[] tabWidths = new int[TAB_KEYS.length];
        int totalTabWidth = 0;
        for (int tab = 0; tab < TAB_KEYS.length; tab++) {
            tabLabels[tab] = I18n.format(TAB_KEYS[tab]);
            // CNPC draws two equal halves, so use even widths to avoid a missing pixel column.
            tabWidths[tab] = (fontRenderer.getStringWidth(tabLabels[tab]) + 7) & ~1;
            totalTabWidth += tabWidths[tab];
        }
        int tabX = guiLeft + 12;
        for (int tab = 0; tab < TAB_KEYS.length; tab++) {
            final int targetPage = tab;
            String label = tabLabels[tab];
            int tabWidth = tabWidths[tab];
            if (totalTabWidth > xSize - 24) {
                tabWidth = (tabWidth * (xSize - 24) / totalTabWidth) & ~1;
                label = fontRenderer.trimStringToWidth(label,
                    tabWidth - 6 - fontRenderer.getStringWidth("…")) + "…";
            }
            GuiMenuTopButton button = new TabButton(30 + tab, tabX,
                guiTop + 5, label, tabWidth, clicked -> switchPage(targetPage));
            button.active = page == tab;
            addTopButton(button);
            button.enabled = !pending;
            hints.add(new Hint(tabX, guiTop + 5, tabWidth, 20, tabLabels[tab]));
            tabX += tabWidth;
        }
        beginGrid(34, ySize - 34, 180);
        if (page == 0) initAiPage();
        else if (page == 1) initVigilancePage();
        else if (page == 2) initHearingPage();
        else if (page == 3) initLinesPage();
        else initIconPage();
        finishGrid();
        int footerY = ySize - 30;
        if (!status.isEmpty()) {
            String message = I18n.format(status);
            addLabel(new GuiNpcLabel(21, fit(message, xSize - 160), guiLeft + 12, guiTop + footerY + 5));
            hints.add(new Hint(guiLeft + 12, guiTop + footerY, xSize - 160, 20, message));
        }
        addButton(new GuiNpcButton(11, guiLeft + xSize - 132, guiTop + footerY, 120, 20, "cnpcstealth.confirm"));
        getButton(11).enabled = received && editable && !pending;
    }
    @Override protected int scrollKey() { return page; }
    @Override protected boolean acceptScroll() { return !pending; }
    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawEditorPanel();
        super.drawScreen(mouseX, mouseY, partialTicks);
        if (hasSubGui()) return;
        Hint current = null;
        for (Hint hint : hints) {
            if (mouseX >= hint.x && mouseX < hint.x + hint.width && mouseY >= hint.y && mouseY < hint.y + hint.height) {
                current = hint;
                break;
            }
        }
        long now = System.currentTimeMillis();
        if (current != hoveredHint) { hoveredHint = current; hintSince = now; }
        if (current != null && now - hintSince >= 500)
            drawHoveringText(fontRenderer.listFormattedStringToWidth(current.text, 250), mouseX, mouseY);
    }
    private void drawEditorPanel() {
        int panelLeft = guiLeft;
        int panelTop = guiTop + PANEL_TOP;
        int panelRight = panelLeft + xSize;
        int panelBottom = guiTop + ySize;
        int[] x = {panelLeft, panelLeft + PANEL_CORNER, panelRight - PANEL_CORNER, panelRight};
        int[] y = {panelTop, panelTop + PANEL_CORNER, panelBottom - PANEL_CORNER, panelBottom};
        int[] u = {0, PANEL_CORNER, 256 - PANEL_CORNER, 256};
        int[] v = {0, PANEL_CORNER, PANEL_TEXTURE_BOTTOM - PANEL_CORNER, PANEL_TEXTURE_BOTTOM};
        mc.getTextureManager().bindTexture(getResource("menubg.png"));
        net.minecraft.client.renderer.GlStateManager.color(1, 1, 1, 1);
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 3; column++) {
                drawPanelSlice(x[column], y[row], x[column + 1], y[row + 1],
                    u[column], v[row], u[column + 1], v[row + 1]);
            }
        }
    }
    private void drawPanelSlice(int left, int top, int right, int bottom,
                                int uLeft, int vTop, int uRight, int vBottom) {
        // Stretch the destination independently of the source UVs to keep borders out of the fill.
        BufferBuilder buffer = Tessellator.getInstance().getBuffer();
        buffer.begin(7, DefaultVertexFormats.POSITION_TEX);
        buffer.pos(left, bottom, 0).tex(uLeft / 256.0, vBottom / 256.0).endVertex();
        buffer.pos(right, bottom, 0).tex(uRight / 256.0, vBottom / 256.0).endVertex();
        buffer.pos(right, top, 0).tex(uRight / 256.0, vTop / 256.0).endVertex();
        buffer.pos(left, top, 0).tex(uLeft / 256.0, vTop / 256.0).endVertex();
        Tessellator.getInstance().draw();
    }
    private void initAiPage() {
        section("cnpcstealth.section.vision");
        aiToggle(10, "cnpcstealth.enabled", enabled);
        aiNumber(0, "cnpcstealth.compact.distance", "cnpcstealth.distance", distance);
        aiNumber(1, "cnpcstealth.compact.angle", "cnpcstealth.angle", angle);
        aiNumber(2, "cnpcstealth.compact.speed", "cnpcstealth.speed", speed);
        aiNumber(5, "cnpcstealth.points.alert", "cnpcstealth.points.alert", alertPoints);
        aiNumber(6, "cnpcstealth.points.detected", "cnpcstealth.points.detected", detectedPoints);
        aiToggle(83, "cnpcstealth.filter.friendly", ignoreFriendlyPlayers);
        aiToggle(84, "cnpcstealth.filter.neutral", ignoreNeutralPlayers);
        section("cnpcstealth.section.reactions");
        aiSelect(15, "cnpcstealth.compact.prealert", "cnpcstealth.prealert", preAlertBehavior.id,
            "cnpcstealth.prealert.none", "cnpcstealth.prealert.once", "cnpcstealth.prealert.track", "cnpcstealth.prealert.hold");
        aiSelect(13, "cnpcstealth.compact.search", "cnpcstealth.search", searchBehavior.id,
            "cnpcstealth.search.look", "cnpcstealth.search.wander", "cnpcstealth.search.none", "cnpcstealth.search.random");
        aiToggle(19, "cnpcstealth.companions.search", callCompanionsOnSearch);
        aiSelect(20, "cnpcstealth.companions.detected", "cnpcstealth.companions.detected", detectedBehavior.id,
            "cnpcstealth.search.none", "cnpcstealth.companions.call");
        aiNumber(12, "cnpcstealth.companions.radius", "cnpcstealth.companions.radius.hint", companionCallRadius,
            callCompanionsOnSearch || detectedBehavior.id != 0 || vigilanceCallCompanions);
        section("cnpcstealth.section.movement");
        aiNumber(7, "cnpcstealth.compact.stationary", "cnpcstealth.multiplier.stationary", stationaryMultiplier);
        aiNumber(8, "cnpcstealth.compact.sneaking", "cnpcstealth.multiplier.sneaking", sneakingMultiplier);
        aiNumber(9, "cnpcstealth.compact.walking", "cnpcstealth.multiplier.walking", walkingMultiplier);
        aiNumber(10, "cnpcstealth.compact.sprinting", "cnpcstealth.multiplier.sprinting", sprintingMultiplier);
    }
    private void initIconPage() {
        section("cnpcstealth.section.icons");
        aiToggle(14, "cnpcstealth.icon", showAwarenessIcon);
        hearingCell(Option.ShowIcon);
        aiNumber(3, "cnpcstealth.compact.iconSize", "cnpcstealth.icon.size", iconSize);
        aiNumber(4, "cnpcstealth.compact.iconOffset", "cnpcstealth.icon.offset", iconOffset);
        aiToggle(18, "cnpcstealth.icon.combat", hideIconInCombat);
        hearingCell(Option.RelatedPlayersOnly);
    }
    private void initVigilancePage() {
        section("cnpcstealth.tab.vigilance");
        aiToggle(80, "cnpcstealth.vigilance.enabled", vigilanceEnabled);
        aiSelect(81, "cnpcstealth.compact.vigilanceBehavior", "cnpcstealth.vigilance.behavior", vigilanceBehavior.id,
            "cnpcstealth.search.look", "cnpcstealth.search.wander", "cnpcstealth.search.none", "cnpcstealth.search.random");
        aiToggle(82, "cnpcstealth.vigilance.companions", vigilanceCallCompanions);
        aiNumber(70, "cnpcstealth.compact.vigilanceMultiplier", "cnpcstealth.vigilance.multiplier.hint", vigilanceMultiplier);
        aiNumber(71, "cnpcstealth.compact.vigilanceDuration", "cnpcstealth.vigilance.duration.hint", vigilanceDuration);
        aiNumber(72, "cnpcstealth.compact.vigilanceCooldown", "cnpcstealth.vigilance.cooldown.hint", vigilanceCooldown);
    }
    private void initLinesPage() {
        hearingCell(Option.DialogueCooldown);
        section("cnpcstealth.tab.lines");
        for (DialogueSettings.Action action : DialogueSettings.Action.values()) cell((x, y, width) -> {
            String full = I18n.format("cnpcstealth.dialogue." + action.id()) + " (" + dialogues.count(action) + ")";
            int id = 1000 + action.ordinal();
            addButton(new GuiNpcButton(id, guiLeft + x, guiTop + y, width, EditorGridLayout.CONTROL_HEIGHT, fit(full, width - 8)));
            getButton(id).enabled = canEdit();
            hints.add(new Hint(guiLeft + x, guiTop + y, width, EditorGridLayout.CONTROL_HEIGHT, full));
        });
    }
    private boolean canEdit() { return received && editable && !pending; }
    private String compact(String key) { return I18n.format(I18n.hasKey(key + ".compact") ? key + ".compact" : key); }
    private void aiNumber(int id, String key, String tipKey, String value) { aiNumber(id, key, tipKey, value, true); }
    private void aiNumber(int id, String key, String tipKey, String value, boolean applicable) {
        cell((x, y, width) -> number(id, compact(key), I18n.format(tipKey), value, x, y, width, applicable));
    }
    private void number(int id, String label, String tip, String value, int x, int y, int width, boolean applicable) {
        int offset = settingLabel(id, label, x, y, width);
        GuiNpcTextField field = new GuiNpcTextField(id, this, fontRenderer, guiLeft + x + offset,
            guiTop + y, width - offset, EditorGridLayout.CONTROL_HEIGHT, value);
        field.setMaxStringLength(24); field.setEnabled(canEdit() && applicable); addTextField(field);
        hints.add(new Hint(guiLeft + x, guiTop + y, offset - 5, EditorGridLayout.CONTROL_HEIGHT, tip));
    }
    private void aiToggle(int id, String key, boolean value) {
        cell((x, y, width) -> toggle(id, compact(key), I18n.format(key), value, x, y, width, true));
    }
    private void toggle(int id, String label, String tip, boolean value, int x, int y, int width, boolean applicable) {
        choice(id, label, tip, new String[]{I18n.format("cnpcstealth.no"), I18n.format("cnpcstealth.yes")},
            value ? 1 : 0, x, y, width, applicable);
    }
    private void aiSelect(int id, String key, String tipKey, int value, String... choices) {
        cell((x, y, width) -> {
            String[] labels = new String[choices.length];
            for (int i = 0; i < labels.length; i++) labels[i] = I18n.format(choices[i]);
            choice(id, compact(key), I18n.format(tipKey), labels, value, x, y, width, true);
        });
    }
    private void choice(int id, String label, String tip, String[] choices, int value, int x, int y, int width, boolean applicable) {
        int offset = settingLabel(id, label, x, y, width);
        String[] labels = new String[choices.length];
        for (int i = 0; i < choices.length; i++) labels[i] = fit(choices[i], width - offset - 6);
        GuiNpcButton button = new GuiNpcButton(id, guiLeft + x + offset, guiTop + y,
            width - offset, EditorGridLayout.CONTROL_HEIGHT, labels, value);
        button.enabled = canEdit() && applicable; addButton(button);
        hints.add(new Hint(guiLeft + x, guiTop + y, offset - 5, EditorGridLayout.CONTROL_HEIGHT, tip + ": " + choices[value]));
        hints.add(new Hint(button.x, button.y, button.width, button.height, choices[value]));
    }
    private int settingLabel(int id, String label, int x, int y, int width) {
        int offset = width / 2;
        addLabel(new GuiNpcLabel(id + 10000, fit(label, offset - 5), guiLeft + x, guiTop + y + 6));
        return offset;
    }
    private void loadHearing(HearingSettings settings) {
        for (Option option : Option.values()) if (!option.isGlobal()) hearingValues.put(option, Double.toString(settings.number(option)));
        hearingFilters = settings.filters;
    }
    private HearingSettings hearingSettings() {
        net.minecraft.nbt.NBTTagCompound tag = new net.minecraft.nbt.NBTTagCompound();
        for (Option option : Option.values()) {
            if (option.isGlobal()) continue;
            double value = Double.parseDouble(hearingValues.get(option));
            option.validate(value);
            tag.setDouble(option.name(), value);
        }
        hearingFilters.write(tag);
        return new HearingSettings(tag);
    }
    private HearingSettings filterDraft() {
        net.minecraft.nbt.NBTTagCompound tag = new net.minecraft.nbt.NBTTagCompound();
        for (Option option : Option.values()) if (option.group == 4)
            tag.setDouble(option.name(), Double.parseDouble(hearingValues.get(option)));
        hearingFilters.write(tag);
        return new HearingSettings(tag);
    }
    private String fit(String text, int width) {
        return fontRenderer.getStringWidth(text) <= width ? text : fontRenderer.trimStringToWidth(text,
            Math.max(0, width - fontRenderer.getStringWidth("…"))) + "…";
    }
    private void initHearingPage() {
        section("cnpcstealth.hearing.group.0");
        hearingCells(Option.Enabled, Option.MaxDistance, Option.RangeMultiplier, Option.MinIntensity,
            Option.BaseSuspicion, Option.GainMultiplier, Option.InvestigationPoints, Option.DecayDelay,
            Option.DecayPerSecond, Option.SumSources);
        section("cnpcstealth.hearing.movement");
        hearingCells(Option.StationaryMultiplier, Option.SneakingMultiplier,
            Option.WalkingMultiplier, Option.SprintingMultiplier);
        section("cnpcstealth.hearing.group.3");
        hearingCells(Option.PreReaction, Option.InvestigationBehavior, Option.ListenSeconds,
            Option.ArrivalBehavior, Option.SearchSeconds, Option.PathTimeout, Option.PathFailure,
            Option.MaxInvestigationSeconds, Option.HoldStage, Option.RefreshSearch, Option.ReturnToOrigin,
            Option.SwitchPolicy, Option.SwitchRatio, Option.SwitchInterval, Option.VisualMultiplier,
            Option.CallCompanions, Option.CallRadius, Option.CallMode);
        section("cnpcstealth.hearing.group.4");
        for (Option option : Option.values()) if (option.group == 4 && option != Option.IgnoreThrownItemSounds)
            hearingCell(option);
        cell((x, y, width) -> {
            addButton(new GuiNpcButton(85, guiLeft + x, guiTop + y, width,
                EditorGridLayout.CONTROL_HEIGHT, "cnpcstealth.hearing.filters"));
            getButton(85).enabled = canEdit();
        });
    }
    private void hearingCells(Option... options) { for (Option option : options) hearingCell(option); }
    private void hearingCell(Option option) { cell((x, y, width) -> addHearingValue(option, x, y, width)); }
    private int hearingChoice(Option option) { return (int) Double.parseDouble(hearingValues.get(option)); }
    private boolean hearingApplicable(Option option) {
        if (option == Option.CallRadius || option == Option.CallMode)
            return hearingChoice(Option.CallCompanions) != 0 || hearingChoice(Option.InvestigationBehavior) == 3;
        if (option == Option.SwitchRatio) return hearingChoice(Option.SwitchPolicy) == 2;
        if (option == Option.SwitchInterval) return hearingChoice(Option.SwitchPolicy) != 0;
        if (option == Option.ListenSeconds)
            return hearingChoice(Option.PreReaction) == 4 || hearingChoice(Option.InvestigationBehavior) == 2;
        return true;
    }
    private void addHearingValue(Option option, int x, int y, int width) {
        int id = HEARING_OPTION + option.ordinal();
        String key = "cnpcstealth.hearing.option." + option.name();
        String full = I18n.format(key), tipKey = "cnpcstealth.hearing.tip." + option.name();
        String tip = full;
        if (option.type == HearingSettings.Type.NUMBER) tip += " [" + option.min + ".." + option.max + "]";
        if (I18n.hasKey(tipKey)) tip += " — " + I18n.format(tipKey);
        boolean applicable = hearingApplicable(option);
        if (option.type == HearingSettings.Type.NUMBER) {
            number(id, compact(key), tip, hearingValues.get(option), x, y, width, applicable);
            visibleHearingFields.add(option);
        } else if (option.type == HearingSettings.Type.BOOLEAN) {
            toggle(id, compact(key), tip, hearingChoice(option) != 0, x, y, width, applicable);
        } else {
            String[] labels = new String[option.choices.length];
            for (int i = 0; i < labels.length; i++) labels[i] = I18n.format("cnpcstealth.hearing.choice." + option.name() + "." + option.choices[i]);
            choice(id, compact(key), tip, labels, hearingChoice(option), x, y, width, applicable);
        }
    }
    private void switchPage(int targetPage) {
        capture();
        page = targetPage;
        initGui();
    }
    @Override
    protected void actionPerformed(GuiButton button) {
        capture();
        if (button.id == 85 && canEdit()) { setSubGui(new HearingFilterEditor(filterDraft(), editable)); return; }
        if (button.id >= HEARING_OPTION && button.id < HEARING_OPTION + Option.values().length) {
            Option option = Option.values()[button.id - HEARING_OPTION];
            hearingValues.put(option, Integer.toString(((GuiNpcButton) button).getValue())); initGui(); return;
        }
        if(button.id>=1000&&button.id<1000+cn.cnpcstealth.config.DialogueSettings.Action.values().length){setSubGui(new DialogueEditor(dialogues,cn.cnpcstealth.config.DialogueSettings.Action.values()[button.id-1000],editable));return;}
        if (button.id == 10) { enabled = ((GuiNpcButton) button).getValue() == 1; initGui(); return; }
        if (button.id == 13) { searchBehavior = SearchBehavior.fromId(((GuiNpcButton) button).getValue()); initGui(); return; }
        if (button.id == 14) { showAwarenessIcon = ((GuiNpcButton) button).getValue() == 1; initGui(); return; }
        if (button.id == 15) { preAlertBehavior = PreAlertBehavior.fromId(((GuiNpcButton) button).getValue()); initGui(); return; }
        if (button.id == 19) { callCompanionsOnSearch = ((GuiNpcButton) button).getValue() == 1; initGui(); return; }
        if (button.id == 20) { detectedBehavior = DetectedBehavior.fromId(((GuiNpcButton) button).getValue()); initGui(); return; }
        if (button.id == 18) { hideIconInCombat = ((GuiNpcButton) button).getValue() == 1; initGui(); return; }
        if (button.id == 80) { vigilanceEnabled = ((GuiNpcButton) button).getValue() == 1; initGui(); return; }
        if (button.id == 81) { vigilanceBehavior = SearchBehavior.fromId(((GuiNpcButton) button).getValue()); initGui(); return; }
        if (button.id == 82) { vigilanceCallCompanions = ((GuiNpcButton) button).getValue() == 1; initGui(); return; }
        if (button.id == 83) { ignoreFriendlyPlayers = ((GuiNpcButton) button).getValue() == 1; initGui(); return; }
        if (button.id == 84) { ignoreNeutralPlayers = ((GuiNpcButton) button).getValue() == 1; initGui(); return; }
        if (button.id != 11 || pending || !editable) return;
        try {
            double d = Double.parseDouble(distance), a = Double.parseDouble(angle), s = Double.parseDouble(speed);
            int size = Integer.parseInt(iconSize), offset = Integer.parseInt(iconOffset);
            int alert = Integer.parseInt(alertPoints), detected = Integer.parseInt(detectedPoints);
            double stationary = Double.parseDouble(stationaryMultiplier);
            double sneaking = Double.parseDouble(sneakingMultiplier);
            double walking = Double.parseDouble(walkingMultiplier);
            double sprinting = Double.parseDouble(sprintingMultiplier);
            double callRadius = Double.parseDouble(companionCallRadius);
            double vigMultiplier = Double.parseDouble(vigilanceMultiplier);
            double vigDuration = Double.parseDouble(vigilanceDuration), vigCooldown = Double.parseDouble(vigilanceCooldown);
            if (!Double.isFinite(vigMultiplier) || vigMultiplier < 1 || vigMultiplier > 1000
                || !Double.isFinite(vigDuration) || vigDuration < 0.05 || vigDuration > VigilanceSettings.MAX_SECONDS
                || !Double.isFinite(vigCooldown) || vigCooldown < 0 || vigCooldown > VigilanceSettings.MAX_SECONDS)
                throw new NumberFormatException();
            if (!Double.isFinite(d) || !Double.isFinite(a) || !Double.isFinite(s)
                || !Double.isFinite(stationary) || !Double.isFinite(sneaking)
                || !Double.isFinite(walking) || !Double.isFinite(sprinting)
                || !Double.isFinite(callRadius) || callRadius < 0 || callRadius > StealthSettings.MAX_COMPANION_CALL_RADIUS
                || d < 1 || d > 128 || a < 1 || a > 360 || s < 1 || s > 1000
                || stationary < 0 || stationary > 1000 || sneaking < 0 || sneaking > 1000
                || walking < 0 || walking > 1000 || sprinting < 0 || sprinting > 1000
                || size < 8 || size > 32 || offset < 0 || offset > 48) throw new NumberFormatException();
            HearingSettings hearing = hearingSettings();
            pending = true; status = "cnpcstealth.saving";
            StealthNetwork.CHANNEL.sendToServer(new EditPacket(editedNpc,
                new StealthSettings(enabled, d, a, s, searchBehavior, showAwarenessIcon, preAlertBehavior,
                    size, offset, hideIconInCombat, alert, detected, stageLines, stageSounds,
                    stationary, sneaking, walking, sprinting, callCompanionsOnSearch, detectedBehavior, callRadius,
                    new VigilanceSettings(vigilanceEnabled, vigilanceBehavior, vigilanceCallCompanions,
                        vigMultiplier, vigDuration, vigCooldown)).withPlayerFilters(ignoreFriendlyPlayers, ignoreNeutralPlayers).withExtras(hearing,dialogues)));
        } catch (IllegalArgumentException e) { status = "cnpcstealth.invalid"; }
        initGui();
    }
    private void capture() {
        if (loadingSnapshot) return;
        for (Option option : visibleHearingFields) {
            GuiNpcTextField field = getTextField(HEARING_OPTION + option.ordinal());
            if (field != null) hearingValues.put(option, field.getText());
        }
        if (getTextField(0) != null) distance = getTextField(0).getText();
        if (getTextField(1) != null) angle = getTextField(1).getText();
        if (getTextField(2) != null) speed = getTextField(2).getText();
        if (getTextField(3) != null) iconSize = getTextField(3).getText();
        if (getTextField(4) != null) iconOffset = getTextField(4).getText();
        if (getTextField(5) != null) alertPoints = getTextField(5).getText();
        if (getTextField(6) != null) detectedPoints = getTextField(6).getText();
        if (getTextField(7) != null) stationaryMultiplier = getTextField(7).getText();
        if (getTextField(8) != null) sneakingMultiplier = getTextField(8).getText();
        if (getTextField(9) != null) walkingMultiplier = getTextField(9).getText();
        if (getTextField(10) != null) sprintingMultiplier = getTextField(10).getText();
        if (getTextField(12) != null) companionCallRadius = getTextField(12).getText();
        if (getTextField(70) != null) vigilanceMultiplier = getTextField(70).getText();
        if (getTextField(71) != null) vigilanceDuration = getTextField(71).getText();
        if (getTextField(72) != null) vigilanceCooldown = getTextField(72).getText();
        for (int i = 0; i < stageLines.length; i++) {
            if (getTextField(20 + i) != null) stageLines[i] = getTextField(20 + i).getText();
            if (getTextField(30 + i) != null) stageSounds[i] = getTextField(30 + i).getText();
        }
    }
    public void receive(StatePacket p) {
        if (!p.editor || !editedNpc.getUniqueID().equals(p.uuid)) return;
        received = true; editable = p.editable;
        if (pending && editable) { p.settings().write(editedNpc); close(); return; }
        boolean rejectedSave = pending && !editable;
        pending = false;
        StealthSettings settings = p.settings();
        loadHearing(settings.hearing); dialogues=settings.dialogues;
        enabled = p.enabled; distance = Double.toString(p.distance); angle = Double.toString(p.angle); speed = Double.toString(p.speed);
        ignoreFriendlyPlayers = settings.ignoreFriendlyPlayers; ignoreNeutralPlayers = settings.ignoreNeutralPlayers;
        callCompanionsOnSearch = settings.callCompanionsOnSearch; detectedBehavior = settings.detectedBehavior;
        companionCallRadius = Double.toString(settings.companionCallRadius);
        vigilanceEnabled = settings.vigilance.enabled; vigilanceBehavior = settings.vigilance.behavior;
        vigilanceCallCompanions = settings.vigilance.callCompanions;
        vigilanceMultiplier = Double.toString(settings.vigilance.multiplier);
        vigilanceDuration = Double.toString(settings.vigilance.duration);
        vigilanceCooldown = Double.toString(settings.vigilance.cooldown);
        searchBehavior = settings.searchBehavior; preAlertBehavior = settings.preAlertBehavior;
        showAwarenessIcon = settings.showAwarenessIcon; hideIconInCombat = settings.hideIconInCombat;
        iconSize = Integer.toString(settings.iconSize); iconOffset = Integer.toString(settings.iconOffset);
        alertPoints = Integer.toString(settings.alertPoints); detectedPoints = Integer.toString(settings.detectedPoints);
        stationaryMultiplier = Double.toString(settings.stationaryMultiplier);
        sneakingMultiplier = Double.toString(settings.sneakingMultiplier);
        walkingMultiplier = Double.toString(settings.walkingMultiplier);
        sprintingMultiplier = Double.toString(settings.sprintingMultiplier);
        System.arraycopy(settings.stageLines, 0, stageLines, 0, stageLines.length);
        System.arraycopy(settings.stageSounds, 0, stageSounds, 0, stageSounds.length);
        status = rejectedSave ? "cnpcstealth.save_failed" : "";
        loadingSnapshot = true;
        try { initGui(); } finally { loadingSnapshot = false; }
    }
    @Override
    public void subGuiClosed(SubGuiInterface subgui) {
        capture();
        if (subgui instanceof HearingFilterEditor) {
            HearingSettings result = ((HearingFilterEditor) subgui).result();
            for (Option option : Option.values()) if (option.group == 4)
                hearingValues.put(option, Double.toString(result.number(option)));
            hearingFilters = result.filters;
        }
        if(subgui instanceof DialogueEditor){dialogues=((DialogueEditor)subgui).result();for(int i=0;i<5;i++){stageLines[i]=dialogues.get(cn.cnpcstealth.config.DialogueSettings.Action.values()[i],0).text;stageSounds[i]=dialogues.get(cn.cnpcstealth.config.DialogueSettings.Action.values()[i],0).sound;}}
        initGui();
    }
    public void unFocused(GuiNpcTextField textfield) { capture(); }
    @Override public void save() { }

    private static final class TabButton extends GuiMenuTopButton {
        TabButton(int id, int x, int y, String label, int width, IButtonListener listener) {
            super(id, x, y, label);
            this.width = width;
            this.listener = listener;
        }
    }
    private static final class Hint {
        final int x, y, width, height;
        final String text;
        Hint(int x, int y, int width, int height, String text) {
            this.x = x; this.y = y; this.width = width; this.height = height; this.text = text;
        }
    }
}
