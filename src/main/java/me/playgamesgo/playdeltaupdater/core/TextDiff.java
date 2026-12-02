package me.playgamesgo.playdeltaupdater.core;

import com.github.difflib.DiffUtils;
import com.github.difflib.patch.AbstractDelta;
import me.playgamesgo.playdeltaupdater.core.model.Hunk;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public final class TextDiff {
    public static final int CONTEXT = 3;

    public static List<String> lines(String text) {
        return new ArrayList<>(Arrays.asList(text.split("\n", -1)));
    }

    public static String join(List<String> lines) {
        return String.join("\n", lines);
    }

    @SuppressWarnings("unused")
    public static List<Hunk> diff(String oldText, String newText) {
        List<String> a = lines(oldText);
        List<String> b = lines(newText);
        List<AbstractDelta<String>> deltas = DiffUtils.diff(a, b).getDeltas();
        List<Hunk> hunks = new ArrayList<>();
        int i = 0;
        while (i < deltas.size()) {
            int j = i;
            while (j + 1 < deltas.size()) {
                AbstractDelta<String> cur = deltas.get(j);
                AbstractDelta<String> next = deltas.get(j + 1);
                int curEnd = cur.getSource().getPosition() + cur.getSource().size();
                if (next.getSource().getPosition() - curEnd > 2 * CONTEXT) break;
                j++;
            }
            AbstractDelta<String> first = deltas.get(i);
            AbstractDelta<String> last = deltas.get(j);
            int firstSrc = first.getSource().getPosition();
            int lastSrcEnd = last.getSource().getPosition() + last.getSource().size();
            int firstDst = first.getTarget().getPosition();
            int lastDstEnd = last.getTarget().getPosition() + last.getTarget().size();

            int lead = Math.min(CONTEXT, firstSrc);
            int trail = Math.min(CONTEXT, a.size() - lastSrcEnd);
            int srcStart = firstSrc - lead;
            int srcEnd = lastSrcEnd + trail;
            int dstStart = firstDst - lead;
            int dstEnd = lastDstEnd + trail;

            hunks.add(Hunk.builder()
                    .pos(srcStart)
                    .lead(lead)
                    .trail(trail)
                    .src(new ArrayList<>(a.subList(srcStart, srcEnd)))
                    .dst(new ArrayList<>(b.subList(dstStart, dstEnd)))
                    .build());
            i = j + 1;
        }
        return hunks;
    }

    public static String apply(String text, List<Hunk> hunks) {
        List<String> target = lines(text);
        int offset = 0;
        int minPos = 0;
        for (Hunk hunk : hunks) {
            boolean placed = false;
            for (int fuzz = 0; fuzz <= CONTEXT && !placed; fuzz++) {
                int cutLead = Math.min(fuzz, hunk.getLead());
                int cutTrail = Math.min(fuzz, hunk.getTrail());
                if (fuzz > 0 && cutLead == 0 && cutTrail == 0) break;
                List<String> src = hunk.getSrc().subList(cutLead, hunk.getSrc().size() - cutTrail);
                List<String> dst = hunk.getDst().subList(cutLead, hunk.getDst().size() - cutTrail);

                if (fuzz > 0 && src.isEmpty()) break;
                int expected = hunk.getPos() + cutLead + offset;
                int at = find(target, src, expected, minPos);
                if (at < 0) continue;
                for (int k = 0; k < src.size(); k++) target.remove(at);
                target.addAll(at, dst);
                offset = at + dst.size() - (hunk.getPos() + cutLead + src.size());
                minPos = at + dst.size();
                placed = true;
            }
            if (!placed) return null;
        }
        return join(target);
    }

    public static String applyChain(String text, List<List<Hunk>> chain) {
        String current = text;
        for (List<Hunk> hunks : chain) {
            current = apply(current, hunks);
            if (current == null) return null;
        }
        return current;
    }

    private static int find(List<String> target, List<String> block, int expected, int minPos) {
        int maxStart = target.size() - block.size();
        if (maxStart < minPos) return -1;
        if (block.isEmpty()) return Math.clamp(expected, minPos, target.size());
        int start = Math.clamp(expected, minPos, maxStart);
        for (int d = 0; ; d++) {
            int up = start - d;
            int down = start + d;
            boolean anyInRange = false;
            if (down <= maxStart) {
                anyInRange = true;
                if (matches(target, block, down)) return down;
            }
            if (d > 0 && up >= minPos) {
                anyInRange = true;
                if (matches(target, block, up)) return up;
            }
            if (!anyInRange) return -1;
        }
    }

    private static boolean matches(List<String> target, List<String> block, int at) {
        for (int i = 0; i < block.size(); i++) {
            if (!target.get(at + i).equals(block.get(i))) return false;
        }
        return true;
    }
}
