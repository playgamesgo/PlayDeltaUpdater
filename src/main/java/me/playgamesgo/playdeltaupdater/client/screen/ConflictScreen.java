package me.playgamesgo.playdeltaupdater.client.screen;

import me.playgamesgo.playdeltaupdater.client.Texts;
import me.playgamesgo.playdeltaupdater.client.UpdateSession;
import me.playgamesgo.playdeltaupdater.client.UpdateSession.Choice;
import me.playgamesgo.playdeltaupdater.core.plan.Resolution;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class ConflictScreen extends PduScreen {
    private static final int ROW_HEIGHT = 24;
    private static final int LIST_TOP = 40;

    private final UpdateSession session;
    private final List<Resolution> conflicts;
    private final Map<Resolution, Choice> choices;
    private int page;

    public ConflictScreen(UpdateSession session) {
        super(Texts.tr("conflicts.title"));
        this.session = session;
        this.conflicts = session.conflicts();
        this.choices = UpdateSession.defaultChoices(conflicts);
    }

    private int rowsPerPage() {
        return Math.max(1, (footerY() - 30 - LIST_TOP) / ROW_HEIGHT);
    }

    private int pageCount() {
        return Math.max(1, (conflicts.size() + rowsPerPage() - 1) / rowsPerPage());
    }

    private int rowWidth() {
        return Math.min(400, this.width - 20);
    }

    @Override
    protected void init() {
        page = Math.min(page, pageCount() - 1);
        int cx = this.width / 2;
        int rowLeft = cx - rowWidth() / 2;

        int start = page * rowsPerPage();
        for (int i = start; i < Math.min(conflicts.size(), start + rowsPerPage()); i++) {
            Resolution conflict = conflicts.get(i);
            int y = LIST_TOP + (i - start) * ROW_HEIGHT;
            button(choiceLabel(conflict), rowLeft + rowWidth() - 90, y, 90, b -> {
                choices.put(conflict, choices.get(conflict) == Choice.REMOTE ? Choice.LOCAL : Choice.REMOTE);
                b.setMessage(choiceLabel(conflict));
            });
        }

        int navY = footerY() - 24;
        Button prev = button(Component.literal("<"), cx - 70, navY, 20, b -> {
            page--;
            rebuildWidgets();
        });
        Button next = button(Component.literal(">"), cx + 50, navY, 20, b -> {
            page++;
            rebuildWidgets();
        });
        prev.active = page > 0;
        next.active = page < pageCount() - 1;
        prev.visible = next.visible = pageCount() > 1;

        int y = footerY();
        button(Texts.tr("conflicts.all_remote"), cx - 154, y, 100, b -> setAll(Choice.REMOTE));
        button(Texts.tr("conflicts.all_local"), cx - 50, y, 100, b -> setAll(Choice.LOCAL));
        button(Texts.tr("conflicts.confirm"), cx + 54, y, 100,
                b -> RestartRequiredScreen.stageAndOpen(session, choices));
    }

    private void setAll(Choice choice) {
        for (Resolution r : conflicts) choices.put(r, choice);
        rebuildWidgets();
    }

    private Component choiceLabel(Resolution conflict) {
        return choices.get(conflict) == Choice.REMOTE ? Texts.tr("conflicts.remote") : Texts.tr("conflicts.local");
    }

    @Override
    protected void drawContents(Draw draw) {
        int cx = this.width / 2;
        draw.centered(this.title, cx, 12, Draw.WHITE);
        draw.centered(Texts.tr("conflicts.subtitle", conflicts.size()), cx, 24, Draw.GRAY);

        int rowLeft = cx - rowWidth() / 2;
        int textWidth = rowWidth() - 96;
        int start = page * rowsPerPage();
        for (int i = start; i < Math.min(conflicts.size(), start + rowsPerPage()); i++) {
            Resolution conflict = conflicts.get(i);
            int y = LIST_TOP + (i - start) * ROW_HEIGHT;
            String path = conflict.getChange().getPath();
            if (draw.font.width(path) > textWidth) {
                path = "..." + tail(draw, path, textWidth - draw.font.width("..."));
            }
            draw.text(path, rowLeft, y + 1, Draw.WHITE);
            draw.text(Texts.tr("conflicts.reason." + conflict.getReason().name().toLowerCase(Locale.ROOT)),
                    rowLeft, y + 11, Draw.GRAY);
        }

        if (pageCount() > 1) {
            draw.centered(Component.literal((page + 1) + " / " + pageCount()), cx, footerY() - 18, Draw.WHITE);
        }
    }

    private static String tail(Draw draw, String text, int width) {
        int start = 0;
        while (start < text.length() && draw.font.width(text.substring(start)) > width) start++;
        return text.substring(start);
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }
}
