package com.bgsoftware.superiorskyblock.core;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * An amount of money typed by a player: 50000, 50 000, 50.000.000, 7.500, 1,5M, 50k, 2md (or 2b), 1e6.
 * A single separator followed by exactly 3 digits (with no suffix) groups thousands, otherwise it is the decimal point.
 * Same rules as /pay and the other commands of the server.
 */
public class MoneyAmount {

    private static final Pattern AMOUNT = Pattern.compile("([0-9][0-9.,]*)(?:(k|m|md|b)|e\\+?(1[0-5]|[0-9]))?");
    private static final Pattern GROUPED = Pattern.compile("[1-9][0-9]{0,2}([.,])[0-9]{3}(?:\\1[0-9]{3})*");

    private MoneyAmount() {

    }

    /**
     * @throws NumberFormatException when the text is not a positive amount.
     */
    public static BigDecimal parse(String text) throws NumberFormatException {
        Matcher matcher = AMOUNT.matcher(text.toLowerCase(Locale.ENGLISH).replaceAll("[\\s\u00A0\u202F_']", ""));
        if (!matcher.matches())
            throw new NumberFormatException(text);

        String number = matcher.group(1);
        boolean shortened = matcher.group(2) != null || matcher.group(3) != null;

        int decimalPoint = Math.max(number.lastIndexOf('.'), number.lastIndexOf(','));
        if (!shortened && GROUPED.matcher(number).matches() || decimalPoint >= 0 && isGrouped(number, decimalPoint))
            decimalPoint = -1;

        String integer = decimalPoint < 0 ? number : number.substring(0, decimalPoint);
        if (integer.indexOf('.') >= 0 || integer.indexOf(',') >= 0) {
            if (!GROUPED.matcher(integer).matches())
                throw new NumberFormatException(text);
            integer = integer.replaceAll("[.,]", "");
        }

        BigDecimal amount = new BigDecimal(decimalPoint < 0 ? integer : integer + "." + number.substring(decimalPoint + 1));

        int zeros = matcher.group(3) != null ? Integer.parseInt(matcher.group(3)) :
                matcher.group(2) == null ? 0 : matcher.group(2).equals("k") ? 3 : matcher.group(2).equals("m") ? 6 : 9;

        amount = amount.multiply(BigDecimal.TEN.pow(zeros)).setScale(2, RoundingMode.DOWN);
        if (amount.signum() <= 0)
            throw new NumberFormatException(text);

        // Plain digits: never written back as 1E+6
        return new BigDecimal(amount.stripTrailingZeros().toPlainString());
    }

    private static boolean isGrouped(String number, int lastSeparator) {
        // 1.500.000k: the same separator more than once can only group thousands
        return number.indexOf(number.charAt(lastSeparator)) != lastSeparator;
    }

}
