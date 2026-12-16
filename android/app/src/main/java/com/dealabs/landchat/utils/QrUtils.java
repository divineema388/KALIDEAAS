package com.dealabs.landchat.utils;

import android.graphics.Bitmap;
import android.graphics.Color;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;

public class QrUtils {
    public static Bitmap generateCrimsonQr(String payload, int sizePx) {
        try {
            QRCodeWriter writer = new QRCodeWriter();
            BitMatrix matrix = writer.encode(payload, BarcodeFormat.QR_CODE, sizePx, sizePx);
            Bitmap bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888);
            int fg = Color.parseColor("#FFFFFF");
            int accent = Color.parseColor("#FF3B5C");
            int bg = Color.parseColor("#150D10");
            for (int x = 0; x < sizePx; x++) {
                for (int y = 0; y < sizePx; y++) {
                    boolean finder = (x < sizePx / 4 && y < sizePx / 4)
                            || (x > sizePx * 3 / 4 && y < sizePx / 4)
                            || (x < sizePx / 4 && y > sizePx * 3 / 4);
                    bmp.setPixel(x, y, matrix.get(x, y) ? (finder ? accent : fg) : bg);
                }
            }
            return bmp;
        } catch (Exception e) {
            return null;
        }
    }
}
