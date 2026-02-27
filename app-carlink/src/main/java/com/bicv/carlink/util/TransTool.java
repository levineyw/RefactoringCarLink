package com.bicv.carlink.util;

public class TransTool {
    public static int[] splitStringWithSpaceToIntArray(String channels) {
        if (channels != null) {
            String[] strArray = channels.split(" ");
            int[] numArray = new int[strArray.length];

            try {
                for (int i = 0; i < strArray.length; i++) {
                    numArray[i] = Integer.parseInt(strArray[i]);
                }
                return numArray;
            } catch (NumberFormatException e) {
            }
        }
        return null;
    }

    public static String joinIntArrayWithSpace(int[] array) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < array.length; i++) {
            sb.append(array[i]);
            if (i < array.length - 1) {
                sb.append(" ");
            }
        }
        return sb.toString();
    }
}
