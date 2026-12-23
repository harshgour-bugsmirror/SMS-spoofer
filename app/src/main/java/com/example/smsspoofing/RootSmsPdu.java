package com.example.smsspoofing;

import java.io.ByteArrayOutputStream;
import java.util.Calendar;
import java.util.TimeZone;

/* loaded from: classes.dex */
public final class RootSmsPdu {
    private RootSmsPdu() {
    }

    public static byte[] pack7bit(String str) {
        int length = str.length();
        byte[] bArr = new byte[((length * 7) + 7) / 8];
        int i = 0;
        for (int i2 = 0; i2 < length; i2++) {
            int iCharAt = str.charAt(i2) & 127;
            int i3 = i / 8;
            int i4 = i % 8;
            bArr[i3] = (byte) (bArr[i3] | (iCharAt << i4));
            if (i4 > 1) {
                int i5 = i3 + 1;
                bArr[i5] = (byte) ((iCharAt >>> (8 - i4)) | bArr[i5]);
            }
            i += 7;
        }
        return bArr;
    }

    public static boolean needsUcs2(String str) {
        for (int i = 0; i < str.length(); i++) {
            if (str.charAt(i) > 127) {
                return true;
            }
        }
        return false;
    }

    public static byte[] createSmsPdu(String str, String str2) {
        boolean z;
        if (str == null) {
            str = "";
        }
        if (str2 == null) {
            str2 = "";
        }
        try {
            ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
            byteArrayOutputStream.write(0);
            byteArrayOutputStream.write(4);
            for (int i = 0; i < str.length(); i++) {
                char cCharAt = str.charAt(i);
                if (cCharAt != '+' && (cCharAt < '0' || cCharAt > '9')) {
                    z = false;
                    break;
                }
            }
            z = true;
            if (!z) {
                byteArrayOutputStream.write(((str.length() * 7) + 3) / 4);
                byteArrayOutputStream.write(208);
                byteArrayOutputStream.write(pack7bit(str));
            } else {
                String strReplace = str.replace("+", "");
                byteArrayOutputStream.write(strReplace.length());
                byteArrayOutputStream.write(str.startsWith("+") ? 145 : 129);
                for (int i2 = 0; i2 < strReplace.length(); i2 += 2) {
                    int i3 = i2 + 1;
                    byteArrayOutputStream.write((strReplace.charAt(i2) - '0')
                            | ((i3 < strReplace.length() ? strReplace.charAt(i3) - '0' : 15) << 4));
                }
            }
            byteArrayOutputStream.write(0);
            boolean zNeedsUcs2 = needsUcs2(str2);
            byteArrayOutputStream.write(zNeedsUcs2 ? 8 : 0);
            Calendar calendar = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
            int i4 = calendar.get(1) % 100;
            int i5 = calendar.get(2) + 1;
            int i6 = calendar.get(5);
            int i7 = calendar.get(11);
            int i8 = calendar.get(12);
            int i9 = calendar.get(13);
            byteArrayOutputStream.write((i4 % 10) | ((i4 / 10) << 4));
            byteArrayOutputStream.write(((i5 % 10) << 4) | (i5 / 10));
            byteArrayOutputStream.write(((i6 % 10) << 4) | (i6 / 10));
            byteArrayOutputStream.write(((i7 % 10) << 4) | (i7 / 10));
            byteArrayOutputStream.write(((i8 % 10) << 4) | (i8 / 10));
            byteArrayOutputStream.write((i9 / 10) | ((i9 % 10) << 4));
            byteArrayOutputStream.write(0);
            if (zNeedsUcs2) {
                byte[] bytes = str2.getBytes("UTF-16BE");
                byteArrayOutputStream.write(bytes.length);
                byteArrayOutputStream.write(bytes, 0, bytes.length);
            } else {
                byteArrayOutputStream.write(str2.length());
                byteArrayOutputStream.write(pack7bit(str2));
            }
            return byteArrayOutputStream.toByteArray();
        } catch (Throwable unused) {
            return new byte[0];
        }
    }
}