package astramusfate.wizardry_tales.client;

import astramusfate.wizardry_tales.chanting.ChantKeyword;
import astramusfate.wizardry_tales.chanting.ChantingCodex;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** Converts speech into the existing chant grammar; it never invokes Minecraft commands. */
public final class VoiceChantNormalizer {
    private static final class Phrase {
        final String text;
        final ChantingCodex.Feature feature;
        Phrase(String text, ChantingCodex.Feature feature) { this.text = text; this.feature = feature; }
    }

    public static final class Result {
        public final String command;
        public final String message;
        Result(String command, String message) { this.command = command; this.message = message; }
        static Result error(String message) { return new Result(null, message); }
    }

    private static final List<Phrase> PHRASES = buildPhrases();

    private VoiceChantNormalizer() {}

    public static Result normalize(String transcript) {
        if (transcript == null || transcript.trim().isEmpty()) return Result.error("No words were recognized.");
        String cleaned = transcript.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_:.' -]", " ")
                .replace('-', ' ').replaceAll("\\s+", " ").trim();
        cleaned = cleaned.replaceAll("\\bcolon\\b", ":")
                .replaceAll("\\bunderscore\\b", "_")
                .replaceAll("\\bdot\\b", ".")
                .replaceAll("\\bupload\\b", "apply");
        cleaned = cleaned.replace("slow fall", "slow_fall").replace("night vision", "night_vision")
                .replace("fire resistance", "fire_resistance").replace("water breathing", "water_breathing")
                .replace("health boost", "health_boost");
        List<String> words = new ArrayList<>(Arrays.asList(cleaned.split(" ")));
        words = normalizeNumbers(words);
        if (words.isEmpty()) return Result.error("No chant was recognized.");

        String keyword = ChantKeyword.getClient().toLowerCase(Locale.ROOT);
        String firstWord = words.get(0);
        if (firstWord.equals(keyword) || firstWord.equals("mana")) {
            words.remove(0);
        } else if ("mana".equals(keyword) && isCommonManaMisrecognition(firstWord)) {
            // Some recognizers map the starter word to a common-sounding word.
            // Push-to-talk makes this a deliberate spoken command, so accept
            // only known first-word substitutions.
            words.remove(0);
        } else if (!isCommandStart(words)) {
            // Holding push-to-talk already marks the start of a chant, so the
            // starter word is optional when the transcript begins with a chant feature.
            return Result.error("Say a Chanting feature, or begin with '" + keyword + "'.");
        }

        if (words.isEmpty()) return Result.error("The chant is empty.");
        if ("cast".equals(words.get(0))) {
            if (!VoiceChantSettings.shortcuts) return Result.error("Saved chant voice shortcuts are disabled.");
            words.remove(0);
            if (words.isEmpty()) return Result.error("Say a saved chant name after 'cast'.");
            String name = join(words, 0, words.size());
            String chant = ChantWheelStorage.findByName(ChantWheelStorage.getSelectedPlaylist(), name);
            if (chant == null) return Result.error("No unique saved chant named '" + name + "' in this playlist.");
            return new Result(chant, null);
        }

        List<String> clauses = splitClauses(words);
        if (clauses.isEmpty()) return Result.error("No valid Chanting words were recognized.");
        String command = keyword + ", " + join(clauses, 0, clauses.size());
        if (command.length() > 256) return Result.error("A voice chant cannot exceed 256 characters.");
        return new Result(command, null);
    }

    private static boolean isCommonManaMisrecognition(String word) {
        return "mother".equals(word) || "marla".equals(word) || "manna".equals(word)
                || "mama".equals(word) || "mara".equals(word);
    }

    private static boolean isCommandStart(List<String> words) {
        String first = words.get(0);
        if ("second".equals(first) && words.size() > 1 && "voice".equals(words.get(1))) return true;
        if ("shape".equals(first) || "filter".equals(first) || "element".equals(first)
                || "set".equals(first) || "add".equals(first) || "cast".equals(first)) return true;
        return findFeature(words, 0, null) != null;
    }

    /** Scores a transcript by how many registered Chanting terms it contains. */
    public static int scoreTranscript(String transcript) {
        if (normalize(transcript).command == null) return Integer.MIN_VALUE;

        String cleaned = transcript == null ? "" : transcript.toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9_:.' -]", " ").replace('-', ' ')
                .replaceAll("\\bupload\\b", "apply").replaceAll("\\s+", " ").trim();
        cleaned = cleaned.replaceAll("\\bcolon\\b", ":")
                .replaceAll("\\bunderscore\\b", "_").replaceAll("\\bdot\\b", ".")
                .replace("slow fall", "slow_fall").replace("night vision", "night_vision")
                .replace("fire resistance", "fire_resistance").replace("water breathing", "water_breathing")
                .replace("health boost", "health_boost");
        List<String> words = normalizeNumbers(new ArrayList<>(Arrays.asList(cleaned.split(" "))));

        int score = 0;
        for (int i = 0; i < words.size();) {
            ChantingCodex.Feature feature = findFeature(words, i, null);
            if (feature == null) {
                i++;
                continue;
            }
            String phrase = matchedText(words, i, feature);
            int phraseLength = phrase.split(" ").length;
            score += 10 + phraseLength;
            i += phraseLength;
        }
        return score;
    }

    private static List<String> splitClauses(List<String> words) {
        List<String> clauses = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        for (int i = 0; i < words.size();) {
            if (i + 1 < words.size() && "add".equals(words.get(i)) && "condition".equals(words.get(i + 1))) {
                flush(clauses, current);
                clauses.add(join(words, i, words.size()));
                break;
            }
            if ("shape".equals(words.get(i)) && i + 1 < words.size()) {
                ChantingCodex.Feature shape = findFeature(words, i + 1, ChantingCodex.Match.SHAPE);
                if (shape != null) {
                    flush(clauses, current);
                    String alias = matchedText(words, i + 1, shape);
                    clauses.add("shape " + alias);
                    i += 1 + alias.split(" ").length;
                    continue;
                }
            }
            if ("filter".equals(words.get(i)) && i + 1 < words.size()) {
                ChantingCodex.Feature filter = findFeature(words, i + 1, ChantingCodex.Match.FILTER);
                if (filter != null) {
                    flush(clauses, current);
                    String alias = matchedText(words, i + 1, filter);
                    clauses.add("filter " + alias);
                    i += 1 + alias.split(" ").length;
                    continue;
                }
            }
            if ("set".equals(words.get(i)) && i + 1 < words.size()
                    && "range".equals(words.get(i + 1))) {
                flush(clauses, current);
                current.append("set range");
                i += 2;
                continue;
            }
            if ("element".equals(words.get(i)) && i + 1 < words.size()) {
                flush(clauses, current);
                current.append("element ").append(words.get(i + 1));
                i += 2;
                continue;
            }

            ChantingCodex.Feature feature = findFeature(words, i, null);
            if (feature != null) {
                String alias = matchedText(words, i, feature);
                if (feature.match == ChantingCodex.Match.SHAPE) {
                    flush(clauses, current);
                    clauses.add("shape " + alias);
                } else if (feature.match == ChantingCodex.Match.FILTER) {
                    flush(clauses, current);
                    clauses.add("filter " + alias);
                } else if (feature.match != ChantingCodex.Match.CONDITION) {
                    flush(clauses, current);
                    current.append(alias);
                } else {
                    append(current, alias);
                }
                i += alias.split(" ").length;
                continue;
            }
            append(current, words.get(i));
            i++;
        }
        flush(clauses, current);
        return clauses;
    }

    private static ChantingCodex.Feature findFeature(List<String> words, int at, ChantingCodex.Match required) {
        for (Phrase phrase : PHRASES) {
            if (required != null && phrase.feature.match != required) continue;
            String[] parts = phrase.text.split(" ");
            if (at + parts.length > words.size()) continue;
            boolean matches = true;
            for (int i = 0; i < parts.length; i++) {
                if (!parts[i].equals(words.get(at + i))) { matches = false; break; }
            }
            if (matches) return phrase.feature;
        }
        return null;
    }

    private static String matchedText(List<String> words, int at, ChantingCodex.Feature feature) {
        for (Phrase phrase : PHRASES) {
            if (phrase.feature != feature) continue;
            String[] parts = phrase.text.split(" ");
            if (at + parts.length > words.size()) continue;
            boolean matches = true;
            for (int i = 0; i < parts.length; i++) {
                if (!parts[i].equals(words.get(at + i))) { matches = false; break; }
            }
            if (matches) return phrase.text;
        }
        return feature.name.toLowerCase(Locale.ROOT);
    }

    private static List<Phrase> buildPhrases() {
        List<Phrase> phrases = new ArrayList<>();
        for (ChantingCodex.Feature feature : ChantingCodex.getAllFeatures()) {
            addPhrase(phrases, feature.name, feature);
            for (String alias : feature.aliases) addPhrase(phrases, alias, feature);
        }
        Collections.sort(phrases, new Comparator<Phrase>() {
            @Override public int compare(Phrase left, Phrase right) {
                int byLength = Integer.compare(right.text.split(" ").length, left.text.split(" ").length);
                return byLength != 0 ? byLength : Integer.compare(right.text.length(), left.text.length());
            }
        });
        return Collections.unmodifiableList(phrases);
    }

    private static void addPhrase(List<Phrase> phrases, String raw, ChantingCodex.Feature feature) {
        if (raw == null) return;
        String text = raw.toLowerCase(Locale.ROOT).replace('_', ' ').trim().replaceAll("\\s+", " ");
        if (text.isEmpty()) return;
        for (Phrase existing : phrases) if (existing.feature == feature && existing.text.equals(text)) return;
        phrases.add(new Phrase(text, feature));
    }

    private static void append(StringBuilder target, String value) {
        if (target.length() > 0) target.append(' ');
        target.append(value);
    }

    private static void flush(List<String> clauses, StringBuilder current) {
        if (current.length() > 0) {
            clauses.add(current.toString().trim());
            current.setLength(0);
        }
    }

    private static String join(List<String> values, int start, int end) {
        StringBuilder result = new StringBuilder();
        for (int i = start; i < end; i++) {
            if (result.length() > 0) result.append(' ');
            result.append(values.get(i));
        }
        return result.toString();
    }

    private static List<String> normalizeNumbers(List<String> source) {
        List<String> output = new ArrayList<>();
        for (int i = 0; i < source.size();) {
            boolean negative = "minus".equals(source.get(i)) || "negative".equals(source.get(i));
            int numberStart = negative ? i + 1 : i;
            if (numberStart >= source.size() || numberValue(source.get(numberStart)) < 0) {
                output.add(source.get(i++));
                continue;
            }
            long whole = 0;
            long section = 0;
            int end = numberStart;
            boolean consumed = false;
            while (end < source.size()) {
                String word = source.get(end);
                int value = numberValue(word);
                if (value >= 0) {
                    consumed = true;
                    if (value == 100) section = Math.max(1, section) * 100;
                    else if (value == 1000) { whole += Math.max(1, section) * 1000; section = 0; }
                    else section += value;
                    end++;
                } else break;
            }
            if (!consumed) { output.add(source.get(i++)); continue; }
            long integer = whole + section;
            if (end < source.size() && "point".equals(source.get(end))) {
                StringBuilder decimal = new StringBuilder(Long.toString(integer)).append('.');
                end++;
                while (end < source.size()) {
                    int digit = numberValue(source.get(end));
                    if (digit < 0 || digit > 19) break;
                    decimal.append(digit);
                    end++;
                }
                String value = decimal.toString();
                output.add(negative ? "-" + value : value);
            } else output.add((negative ? "-" : "") + integer);
            i = end;
        }
        return output;
    }

    private static int numberValue(String word) {
        switch (word) {
            case "zero": return 0; case "one": case "a": return 1; case "two": return 2;
            case "three": return 3; case "four": return 4; case "five": return 5;
            case "six": return 6; case "seven": return 7; case "eight": return 8;
            case "nine": return 9; case "ten": return 10; case "eleven": return 11;
            case "twelve": return 12; case "thirteen": return 13; case "fourteen": return 14;
            case "fifteen": return 15; case "sixteen": return 16; case "seventeen": return 17;
            case "eighteen": return 18; case "nineteen": return 19; case "twenty": return 20;
            case "thirty": return 30; case "forty": return 40; case "fifty": return 50;
            case "sixty": return 60; case "seventy": return 70; case "eighty": return 80;
            case "ninety": return 90; case "hundred": return 100; case "thousand": return 1000;
            default: return -1;
        }
    }
}
