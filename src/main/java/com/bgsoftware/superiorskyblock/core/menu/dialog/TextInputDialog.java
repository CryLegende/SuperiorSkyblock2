package com.bgsoftware.superiorskyblock.core.menu.dialog;

import com.bgsoftware.common.annotations.Nullable;
import com.bgsoftware.superiorskyblock.core.formatting.Formatters;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * A native dialog with one text field and two buttons, the confirm button first, then the cancel one (also run by
 * Escape). Shown with {@link TextInputDialogs}, which falls back to the chat for clients that cannot show it.
 */
public class TextInputDialog {

    private final Texts texts;
    @Nullable
    private final String error;
    private final String initial;
    private final int maxLength;
    private final int maxLines;
    private final Callback callback;

    /**
     * @param texts     the texts of the dialog
     * @param error     a line shown under the title (the text was refused), or null
     * @param initial   the text already written in the field
     * @param maxLength the most characters the field accepts
     * @param callback  what is done with the answer
     */
    public TextInputDialog(Texts texts, @Nullable String error, String initial, int maxLength, Callback callback) {
        this(texts, error, initial, maxLength, 1, callback);
    }

    /**
     * @param maxLines the most lines the field accepts: more than one gives a field of several lines, its lines
     *                 being separated by \n in the text
     */
    public TextInputDialog(Texts texts, @Nullable String error, String initial, int maxLength, int maxLines,
                           Callback callback) {
        this.texts = texts;
        this.maxLines = Math.max(1, maxLines);
        this.error = error == null || error.isEmpty() ? null : error;
        this.maxLength = Math.max(1, maxLength);
        // The client refuses a dialog whose initial text is longer than the field.
        this.initial = initial.length() > this.maxLength ? initial.substring(0, this.maxLength) : initial;
        this.callback = callback;
    }

    public List<String> getTitle() {
        return texts.title;
    }

    public List<String> getText() {
        return texts.text;
    }

    @Nullable
    public String getError() {
        return error;
    }

    public String getLabel() {
        return texts.field;
    }

    public String getConfirmLabel() {
        return texts.confirm;
    }

    public String getCancelLabel() {
        return texts.cancel;
    }

    public String getInitial() {
        return initial;
    }

    public int getMaxLength() {
        return maxLength;
    }

    /**
     * The most lines of the field, 1 for a field of one line.
     */
    public int getMaxLines() {
        return maxLines;
    }

    public Callback getCallback() {
        return callback;
    }

    /**
     * The same dialog, shown again with an error line under the title and the text the player wrote.
     */
    public TextInputDialog withError(@Nullable String error, String written) {
        return new TextInputDialog(texts, error, written, maxLength, maxLines, callback);
    }

    /**
     * What is done with the answer. Every method is called on the main thread, once per shown dialog.
     */
    public interface Callback {

        /**
         * Checks the written text when the confirm button is clicked.
         *
         * @return null to accept the text ({@link #onSubmit} follows), or a line to show under the title: the dialog
         * stays open with the text kept (an empty line shows it again without an error)
         */
        @Nullable
        default String check(Player player, String text) {
            return null;
        }

        /**
         * The text was accepted. The dialog is already closed.
         */
        void onSubmit(Player player, String text);

        /**
         * The cancel button was clicked, or Escape. The dialog is already closed.
         */
        default void onCancel(Player player) {
        }

        /**
         * The dialog was not answered in time. The dialog is already closed.
         */
        default void onExpire(Player player) {
        }

    }

    /**
     * Texts of a dialog, read from a dialog section of a menu file so the staff can change them.
     */
    public static class Texts {

        private final List<String> title;
        private final List<String> text;
        private final String field;
        private final String confirm;
        private final String cancel;
        private final Map<String, String> errors;

        private Texts(List<String> title, List<String> text, String field, String confirm, String cancel,
                      Map<String, String> errors) {
            this.title = title;
            this.text = text;
            this.field = field;
            this.confirm = confirm;
            this.cancel = cancel;
            this.errors = errors;
        }

        /**
         * Texts with &amp; color codes.
         *
         * @param errors pairs of error key and error line
         */
        public static Texts of(List<String> title, List<String> text, String field, String confirm, String cancel,
                               String... errors) {
            Map<String, String> errorLines = new HashMap<>();
            for (int i = 0; i + 1 < errors.length; i += 2)
                errorLines.put(errors[i], color(errors[i + 1]));
            return new Texts(colorLines(title), colorLines(text), color(field), color(confirm), color(cancel),
                    Collections.unmodifiableMap(errorLines));
        }

        /**
         * Reads a dialog section: title (lines), text (lines), field, confirm, cancel and errors (key: line).
         * Missing entries keep the given defaults.
         */
        public static Texts parse(@Nullable ConfigurationSection section, Texts defaults) {
            if (section == null)
                return defaults;

            Map<String, String> errors = new HashMap<>(defaults.errors);
            ConfigurationSection errorsSection = section.getConfigurationSection("errors");
            if (errorsSection != null) {
                for (String key : errorsSection.getKeys(false))
                    errors.put(key, color(errorsSection.getString(key, "")));
            }

            return new Texts(
                    readLines(section, "title", defaults.title),
                    readLines(section, "text", defaults.text),
                    section.isString("field") ? color(section.getString("field")) : defaults.field,
                    section.isString("confirm") ? color(section.getString("confirm")) : defaults.confirm,
                    section.isString("cancel") ? color(section.getString("cancel")) : defaults.cancel,
                    Collections.unmodifiableMap(errors));
        }

        /**
         * Reads the dialog section of the item of a menu file (items.&lt;item&gt;.dialog).
         */
        public static Texts parseItem(ConfigurationSection menuConfig, String item, Texts defaults) {
            return parse(menuConfig.getConfigurationSection("items." + item + ".dialog"), defaults);
        }

        /**
         * Reads the dialog section of the item of a menu file that is placed at the given button key (a key of the
         * menu file whose value is the character of the item).
         */
        public static Texts parseButton(ConfigurationSection menuConfig, String buttonKey, Texts defaults) {
            for (char item : menuConfig.getString(buttonKey, "").toCharArray()) {
                ConfigurationSection section = menuConfig.getConfigurationSection("items." + item + ".dialog");
                if (section != null)
                    return parse(section, defaults);
            }
            return defaults;
        }

        public List<String> getText() {
            return text;
        }

        public String getConfirmLabel() {
            return confirm;
        }

        public String getCancelLabel() {
            return cancel;
        }

        /**
         * The same texts with {0}, {1}... replaced by the given values in the title, text, field and buttons.
         */
        public Texts format(Object... args) {
            return new Texts(replace(title, args), replace(text, args), replace(field, args), replace(confirm, args),
                    replace(cancel, args), errors);
        }

        /**
         * An error line, with {0}, {1}... replaced by the given values, or an empty line if there is none.
         */
        public String getError(String key, Object... args) {
            String error = errors.getOrDefault(key, "");
            for (int i = 0; i < args.length; ++i)
                error = error.replace("{" + i + "}", String.valueOf(args[i]));
            return error;
        }

        private static String replace(String line, Object[] args) {
            for (int i = 0; i < args.length; ++i)
                line = line.replace("{" + i + "}", String.valueOf(args[i]));
            return line;
        }

        private static List<String> replace(List<String> lines, Object[] args) {
            List<String> replaced = new ArrayList<>(lines.size());
            for (String line : lines)
                replaced.add(replace(line, args));
            return Collections.unmodifiableList(replaced);
        }

        private static List<String> readLines(ConfigurationSection section, String path, List<String> def) {
            if (section.isList(path))
                return colorLines(section.getStringList(path));
            if (section.isString(path))
                return Collections.singletonList(color(section.getString(path)));
            return def;
        }

        private static List<String> colorLines(List<String> lines) {
            List<String> colored = new ArrayList<>(lines.size());
            for (String line : lines)
                colored.add(color(line));
            return Collections.unmodifiableList(colored);
        }

        private static String color(@Nullable String text) {
            return text == null ? "" : Formatters.COLOR_FORMATTER.format(text);
        }

    }

}
