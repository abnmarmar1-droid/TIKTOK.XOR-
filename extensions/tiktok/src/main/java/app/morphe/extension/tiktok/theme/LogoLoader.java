package app.morphe.extension.tiktok.theme;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.os.SystemClock;
import android.util.Base64;
import android.view.View;
import android.view.ViewGroup;

import java.util.Map;
import java.util.WeakHashMap;

import app.morphe.extension.tiktok.settings.Settings;

/** The loading spinner drawn as a floating logo with twinkling stars around it. */
public final class LogoLoader {
    private static final Paint PAINT = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private static Bitmap logo;
    /** Custom branding is a short accent, not a replacement for a real loading state forever. */
    private static final long CUSTOM_SPINNER_WINDOW_MS = 1800L;
    private static final Map<View, Long> CUSTOM_SPINNER_STARTED = new WeakHashMap<>();
    private static final Map<View, Boolean> DETACH_LISTENERS = new WeakHashMap<>();

    private LogoLoader() {
    }

    /** Called at the top of the spinner's onDraw. True when it has been drawn here. */
    public static boolean draw(View view, Canvas canvas) {
        String style = Settings.LOADING_STYLE.get();
        if ("tiktok".equals(style)) {
            synchronized (CUSTOM_SPINNER_STARTED) { CUSTOM_SPINNER_STARTED.remove(view); }
            return false;
        }
        if (!withinCustomWindow(view)) return false;
        return draw(view, canvas, style);
    }

    /** Keep the custom mark brief; after that TikTok draws its own native loading dots. */
    private static boolean withinCustomWindow(View view) {
        long now = SystemClock.uptimeMillis();
        synchronized (CUSTOM_SPINNER_STARTED) {
            Long started = CUSTOM_SPINNER_STARTED.get(view);
            if (started == null) {
                CUSTOM_SPINNER_STARTED.put(view, now);
                if (!DETACH_LISTENERS.containsKey(view)) {
                    DETACH_LISTENERS.put(view, Boolean.TRUE);
                    view.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
                        @Override public void onViewAttachedToWindow(View attached) { }
                        @Override public void onViewDetachedFromWindow(View detached) {
                            synchronized (CUSTOM_SPINNER_STARTED) {
                                CUSTOM_SPINNER_STARTED.remove(detached);
                            }
                        }
                    });
                }
                return true;
            }
            return now - started < CUSTOM_SPINNER_WINDOW_MS;
        }
    }

    /** Draws one named style, which is also how the picker previews them. */
    public static boolean draw(View view, Canvas canvas, String style) {
        // The spinner's box is small: let the art spill over a little and shrink it to suit.
        android.view.ViewParent parent = view.getParent();
        for (int i = 0; i < 4 && parent instanceof ViewGroup; i++, parent = parent.getParent()) {
            ((ViewGroup) parent).setClipChildren(false);
            ((ViewGroup) parent).setClipToPadding(false);
        }
        float dp = view.getResources().getDisplayMetrics().density;
        float box = Math.max(Math.min(view.getWidth(), view.getHeight()), 56 * dp);
        float scale = Math.min(1f, box / (104 * dp));
        int save = canvas.save();
        canvas.scale(scale, scale, view.getWidth() / 2f, view.getHeight() / 2f);
        try {
            if ("shapes".equals(style)) return shapes(view, canvas);
            return logo(view, canvas);
        } catch (RuntimeException failure) {
            // A spinner is never worth closing the app over.
            return false;
        } finally {
            canvas.restoreToCount(save);
        }
    }

    /** One filled shape that turns while it flows from a circle to 3, 4, 5 and 9 lobes. */
    private static boolean shapes(View view, Canvas canvas) {
        if (view.getParent() instanceof ViewGroup) ((ViewGroup) view.getParent()).setClipChildren(false);
        float dp = view.getResources().getDisplayMetrics().density;
        float time = SystemClock.uptimeMillis() / 1000f;
        int[] lobes = {0, 4, 9, 3, 5};
        float step = time / 0.65f;
        int from = (int) step % lobes.length;
        float mix = step - (int) step;
        mix = mix * mix * (3 - 2 * mix);
        float cx = view.getWidth() / 2f, cy = view.getHeight() / 2f;
        Path path = new Path();
        for (int i = 0; i <= 120; i++) {
            double a = i * Math.PI * 2 / 120;
            float one = bump(lobes[from], a);
            float two = bump(lobes[(from + 1) % lobes.length], a);
            float radius = 20 * dp * (one + (two - one) * mix);
            double turn = a + time * 2.6;
            float x = cx + (float) Math.cos(turn) * radius;
            float y = cy + (float) Math.sin(turn) * radius;
            if (i == 0) path.moveTo(x, y);
            else path.lineTo(x, y);
        }
        path.close();
        PAINT.setColor(0xFF8764D8);
        PAINT.setAlpha(255);
        canvas.drawPath(path, PAINT);
        view.postInvalidateOnAnimation();
        return true;
    }

    private static float bump(int lobes, double angle) {
        return lobes == 0 ? 0.9f : 0.9f + 0.14f * (float) Math.cos(lobes * angle);
    }

    private static boolean logo(View view, Canvas canvas) {
        if (logo == null) {
            byte[] bytes = Base64.decode(data(), Base64.DEFAULT);
            logo = BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
            if (logo == null) return false;
        }
        // The spinner's own box is only as big as two dots.
        if (view.getParent() instanceof ViewGroup) ((ViewGroup) view.getParent()).setClipChildren(false);
        float dp = view.getResources().getDisplayMetrics().density;
        float time = SystemClock.uptimeMillis() / 1000f;
        float cx = view.getWidth() / 2f, cy = view.getHeight() / 2f;
        float half = 28 * dp * (1f + 0.05f * (float) Math.sin(time * 4));
        float width = half * logo.getWidth() / logo.getHeight();
        float lift = 3 * dp * (float) Math.sin(time * 3);
        PAINT.setAlpha(255);
        canvas.drawBitmap(logo, null,
                new RectF(cx - width, cy - half + lift, cx + width, cy + half + lift), PAINT);
        for (int i = 0; i < 5; i++) {
            double angle = time * 0.9 + i * Math.PI * 2 / 5;
            float pulse = 0.5f + 0.5f * (float) Math.sin(time * 5 + i * 1.7);
            star(canvas, cx + (float) Math.cos(angle) * 38 * dp, cy + (float) Math.sin(angle) * 34 * dp,
                    (2 + 4 * pulse) * dp, (int) (90 + 165 * pulse));
        }
        PAINT.setStyle(Paint.Style.STROKE);
        PAINT.setStrokeWidth(2 * dp);
        PAINT.setColor(0xFF6240AE);
        for (int i = 0; i < 3; i++) {
            double angle = -time * 1.3 + i * Math.PI * 2 / 3;
            canvas.drawCircle(cx + (float) Math.cos(angle) * 44 * dp,
                    cy + (float) Math.sin(angle) * 40 * dp, (3 + i) * dp, PAINT);
        }
        PAINT.setStyle(Paint.Style.FILL);
        view.postInvalidateOnAnimation();
        return true;
    }

    private static void star(Canvas canvas, float x, float y, float r, int alpha) {
        Path path = new Path();
        path.moveTo(x, y - r);
        path.quadTo(x, y, x + r, y);
        path.quadTo(x, y, x, y + r);
        path.quadTo(x, y, x - r, y);
        path.quadTo(x, y, x, y - r);
        PAINT.setColor(0xFF9B7BE8);
        PAINT.setAlpha(alpha);
        canvas.drawPath(path, PAINT);
    }

    private static String data() {
        return new StringBuilder()
                .append("iVBORw0KGgoAAAANSUhEUgAAAJQAAACoCAMAAAAxWjcwAAAAwFBMVEWsmNqkkNXp2f6upd+Ia8meh9TEsfEAAP9mT6")
                .append("ADAnv/f///AP+nWquHcrazdvDVrPWRe8N8H3x6W8ZsYptVVV2CbbZ/P7+SgL57a61mZsyRfcEA//+PfLeRkbaVgr7/")
                .append("/wB8Z6jQwv8AAACHZdddQadkRa5cPaf//f9vVq5bQZt6Y7V6WcdgPquPeMd/f75XPZu2oueqqf25pue/f7+Ca7iIdL")
                .append("t/f//KuPSKdbyahsuYhMp/f3+oldaqqqrVw/xVVarAK89+AAAAQHRSTlNpnRkU6eRKAfYCAgEDrAQRpwP+BgPTBNup")
                .append("BXQBYgefAXlIAP7+/v4G/v39/v70BPxmBFIE+PECM9CwywKNAy0DqePYfgAAEn9JREFUeNrNXAl7okqzbhDUaBKTzJ")
                .append("mzfdu9HZpuUMAFxd3//69uVTcuCM0SmXyX5zw5mZloXquqq+qtpQlt8+lRM+lcnxk85+8TTvntj57ov5njsDf1lyNK")
                .append("hOt6Poe3oJS0iWlHSSx0jzWiq5uffacbCYo+SYiciMhhvoLYJqgVPy49z9E8bMt7Nz8cUkO4jrPkhwH86ZluhIN/al")
                .append("1SIZ0KwMSKQXlL81aBISrMiQQACMOQJoHjuGyj5NYmqAX8nkJBuS5+jTOgODWXLkKd4l8ebea4iDBsH9RURMxlRQ8g")
                .append("8490cPPTB9AfCtC3DGMTswgBpoehbfUhqM/8w1BTczq7+Wm+SwKUq8sEYnZYFKeCahXUjM7BTDSg2EU5V1F1g/RcoH")
                .append("oj36DP/DtBiQlzxCYLCo7cdIlqwydivnHxZO2qTwtqDKCYdf+CA03sWDDPY8K35pSeXUbbNqUBZYHZePGdU0fZ8i7Z")
                .append("rH++GITT3eUfv0lSFpuA0WQtXaEq+rZ1myo+fWjprjB4mH9RCP7y6f1wK8NvMvTPMR6wNa/3Ri2rz3c0oCzw2K7fpa")
                .append("HmtXzHvx8U6g+dwqkY0nPGqtoH5RSDGqcxeaWRlGmCS2jgp1aLcDGoF/v0kpKm7hPwTQWpISfbeLmd07C2R1/dfH0A")
                .append("FERf5gU5VwWYVtyIHUjxPvfpb6kGxWlC/oeMaqAqBzWGXMETe9q5f9krJb4MNlE8p8+1QA3oPBBMBPNqVAjK09mUMn")
                .append("UvyFkVKG/pZZPTKlDDHg9kfgGCH1YneWWgxuoA8g6/08TRl6Agf0kDEal2iL5KLLq5GNHIJcDzMZlA0jRfdO6icgrq")
                .append("mjFXgTpJ0gGP1sfUB2VhCtpf39k6v6qvv+V1cvQBNePo8il2j4FCW3c8iIA/eFYZxufF0E81QEnOIUXl+aQXVqYueu")
                .append("d5tnUGb5QNNsMdN3wPnniferFyULMf1ELKKHPoLf2x4o+BsiZIYIJu1i+AAvdWv29dwJaAWo3Aafwvao8FiCo+Uvqv")
                .append("0arKT5WBgmQBP2CQZGUFH5Vz+NKpCjMHNDlzv4Q01vMN5HMi2B/R9AcPgAIFTlBWx+xRVnlWWBWQwScdpxtfkkvwUW")
                .append("t1Av3t3KRae68D6hNSUESV0Ky7Gvaq8ylO5xtM6SX/AW6E5Qf4LmJiaXR1vr08zFwTY7QFsKvTqlmSBy4TyI8LFu5G")
                .append("nrDNgRkIRdG8iAU6VLVAgazQrCRdnzUCNeTrfurQQDQJvDoBwSlYLkQoyh8ABd4Kz2AMPC/k9UHtqAmeH6MLs7H+sE")
                .append("IQR8MWijdmyycNbUoFQTiEkdgmtBhWBSgRbOYoZpDN1P6UXpRFuvyxLiiwKxdMI2IoLDob8nrqG9CNSKOL5K4HOrV8")
                .append("ZfZOBFFwp3Webh1Qn5aYyCgvtnN0T6taoFbUtEQ/cpUNLc1dEkjBwfv0hZ3QwYOgpApVxUXCOj3XoVgc/ObaF7LchS")
                .append("7BYJjuROCpLKINzAsJyq0FSiaicAwj5m/hHSn9LRzshhXOE/WcGEtfRr21uZTW5K/3CaeU0xZAQdIOHkvCggM+V+95")
                .append("eg/DVUmY4TOIM3yO9VHg2zLMbAi+NOS0HVAorIlUQCRE/Ea6Jj/XmAskdAl/EIx4LBPcNKGipwMvD8hNQCGsiStDNH")
                .append("AZIYL1y2Y/TYBw3aWmWXsZhv/ZgEW6+Hng0D3zSuLQDJTypCphQ/MFZGLZyUqqp7KITLyRB0omefNhSFsHpSxefmoF")
                .append("LWIvGVArOrfWez7InkK0caRsa0571Zlnc1BnXKnAHEjiSSYKB5CTZpPVnSwsg9qFQUP6i0AhrrEqbEP2trwF9Tt6I8")
                .append("d5UVX/s5X9YwT0FSKVf6zBZr4OSiETSiUk2y0BpFlQtMe3EKUgIPAqTI+DUtS+CNSf9LdsxEm2AlLOZLj6HlDsAurw")
                .append("Tp9+e3rD3OTPp6cnelOxgQSB/JNwWl0abBuUemSz5CWfMtQsBbUDyklBgS/YrOGRCZOP31l73utdI85hVqeE2qqk0B")
                .append("cwxThVRQas7cJWmxX32wP1mypiMOVTGf6fXdpc/y1QJzCmKNfHbA6qJnEoA4X066y+xJa951R7+G1A8nXAx8uLjIm6")
                .append("oEAkHWL88++/16i/n8ab8TfpUD5qFdRYRjf4b1wBqsglsJdH2rVaUCgnFINbCisLahC+hz/CN0wg/jz9eH8PD+2Csr")
                .append("Ay5boRmK470cPKSyqUAfk+9jXrtutACcwuhe8rlg0AxxpQE9YYVI8PZrPZYhEuXsPn2aC+pJBQCeM4MmJ5ztErjq16")
                .append("oPbwQQBUYTowXM3CPJO+r0WWgPJiZFJHw8e2MahyUiAuAOU6GVCcJkG/vyQFxRCeAuI8mROyx4eQ+fGObYVaSVmyfm")
                .append("cOZicgSFuEJW2e3ePKg4IPPt9s5nfVLNDZDPkrPxKyDWIwi8sT7DPTK6WgHNlsgOx6RPl06+O0jcyBUV7jW3bj3IFS")
                .append("n/tOJzuUEZ8bAaBh2Em8PlFwzATIRQko9xIj8BVdrBEqXBM58SEUMllRs+4o1uB0V147KEa69AWLIvdmSESWX+461f")
                .append("VAgeQV+8bev6PeD7Q2Ud/BgbgHdfeMwORNgjWFyJUWMEllJGcuJm4zUDdttcMJP+s2Bk8RqbQEcE2QmFaBWoHisIDn")
                .append("YPUlfVkqKTAo2VPMgiqxKfiF2V7fCo84J1IHaBPOVQVrPSisIiepW1HRAU3SyjY6m4By7hqQqm/M53urj+bqeJ6H4F")
                .append("z2pi1wgDmaAMlNIWXOyGWkpr76QDMFXVEO1EACI8Z2fT7YkJ8QXUeNk0BNaLnFQaFAUvowowF14wEpN5MpIcQghBar")
                .append("j6Pm0iacm5PRuUjP3EcldQVWXck7gH+TSTtmxmNt56ABKCz56EGddbmAoBqGs0JQC8pt35MlmpLUp3VQpZKaISWOpE")
                .append("P7KO2x5Axdf/rGpeqrBvVKuwHzZJ44/mwNlPsQqGfkgFjxm1SQkm8EtQBMkXSwoqrt4zYAZT2ivhDrZpiClauusaQe")
                .append("ATXDIUeANKnGVOw8f4Ghv0o5oYnXILPfBGpAk1R31v8bUPCSrcwi6tUCmjnPL4IaHriNmXPd+sS3gJpR8oEstoaNf0")
                .append("V9XwozO3oMnAaY9Eme0xqo4QoNCpxBDUxj+TBH46faA4U9mAhiMKvTF0iT6tzc7Uw7vfglULueiR5qUuoMLHHuoKT0")
                .append("4deCGnJZYCxLn5B5IwNKGyiSdtxPn82081NfATWgRzk/WDb5xBRddKNUUH1gH3ezAGFJjp5nM1WgOFg5+nKrvDcOJB")
                .append("kYX7y0Ni9v2/Xy53ae5fjNKFYFqJmKL+5Y7yhxDsTzhL82zp1eOfA0zA0VtpYO7+R6j6sfhYRTCZjEUs5PURwff7pp")
                .append("kPwSUCCoOIJTPi6bl4mAJGLR6zRLR+B6vFd/ULA5KKzg6eMwlprlDA9ACldf7CF/4fTxNR53UWLi/eW0bCChfVAz2h")
                .append("H66rYcderjvKH5QMm68ek7oZnrtCe9ZN8+1uqJtAeKp0MaY+26hGcnkCl/K6hn2tHPFzHZz0pq9o7ay6d2fK/dK8HY")
                .append("60HUrdnPajPJk72rceHJw0mzDf2LPg6KNQNlynTjQ9NQ8ZZHOvh+UPNYuz/lOriUENLvB0WEhsKkmy6c/xdAbZimOC")
                .append("Ytal854fIrQHG0cy2o+FhnSqJ9SfU1lc2xHBHkPdoKqGbO8yhdp6XRnlHfzNsENY+j4jKLrIqRJqBeMUsoPDQg9Ubq")
                .append("k3xPBypOGphUi6CIX7zPPMZSnW6e+peDEp4GFHLThrMu818NChtpb/S96QBOS6BwDrfYteg67/rTp9mulUl1W6DeGg")
                .append("1OtAyqsB6Pxc9G00qvckeq6M0+7tq1D4CaNPhwab9POIX+5cNpCErbi55MGvopSUEmk3tbCGw7ECLq1xc7mSI7ZpqW")
                .append("gug0ANWjHIci7pm2PU1MM9kv+5uqVbzb2KcFJRcJ6oeZFT3G+STWTusPiV0/jhLex/pX4b0LLu7t1D9+4XCeJ8hAzz")
                .append("qdp9MspN2kvqT4TyzAjjW0ITaHu/qSMnLuJTBSKmTOGhxjQrcaUOoyj/r6W6nR9SwvsjurDu1st2Cbq0EDUAbuXxZO")
                .append("h4HD61vmjtcNMrjwe689k674Vohtk2QRiQM2Glgx7WNePK8rqhm3nHvvEtgQPDmYv39s4vAI7cY61i5Ju82feE1BCe")
                .append("++wCynRbGS1oSpISjJHAqNaizL0vs6rH12oAluE7Pc2fuXvBOI/eS7BqB+V2dGKyrnfr+z8Omc+Ebkizc2p+8cSS22")
                .append("ceoPs5JQrV4y3cULDtua1bI6UcP32H26YU9ph+NuPETpPxroD+tTvqNrNghX7chXmFVvQY1YFv2zmAzOOzJzYMz1p/")
                .append("WHkbHmiZ5K0yrCkTlc/C4dTueQcgYOg1h888mCAOSE7VYr7ZsE3apC7g2oAyYcLtOOITsQlwHVq1ZYgyc6XXo4HMNu")
                .append("fMG+i1uOJ25crqQCVDTs1NkBIPhhYodpB2dldViAXWmExZ8p38ceu62SBDbBMPwK+jI+PXYZcd/LYu7p0KtWn0yDWO")
                .append("kYucOCKQgrZ6odXGw72r5q0l8D3hFl0sGNb9+73iYWiaVBEq666DU6DnJ4q7QLEoPPgV91u0q3C99xSC5Qc3uX1weo")
                .append("bDRqc2rfbQR4TMTrTckG8tXQZatWZ1WKlgIqFm/QTIBKrMLFInyWKz/meUju5tWQQb2CLLqA1sldceZGjoiNiiQGQU")
                .append("EkiCNNqnCWFXZnWWxJ8z0/R7Jd4li9m3GakK2AMRMrFunua7qkcBWXt67T71txq+85rOSeioncV3SZ8D8twyA40fcG")
                .append("v1aumk+yU+8BGc4w5twJ6bwBgyuipCLJJmlPTIpKlO5RXuc9cfJR9rfxd92P6wSk16FdABVlMUlUnoi3xOT/qdPYll")
                .append("blOGU95LSrLb+6lxHWSX6sHNR32vF9gKOukXuLysGWYZfX8+jycjF0NeV7zeMUz2VYVzPpDokdHC6ekM3av17mh5h8")
                .append("7M/RavdJztnQXkTMcUX1WAKiwqnoiavxuOgSOjLO8QRDYnrswHlic3HWqyspCiFXXq5SPVWC0xsfjH2Mx2NdH9zGPX")
                .append("r6Kn1t104HRkFOe/r7oHZAPvd/cX+k1uxU1RPY3UR5/JCattzxciFU0b+aTgXhHqTn1JsyKxmpwPQgkFTdmB85XY1A")
                .append("Vp66SaZbO3e5gFpx0wZnNWHsQSHZe8NGWJ9+sE0oMKyp2kppQGjILete4pSgKx7ChHrjc1tdH4GrJTtprU0Y5O1M3o")
                .append("KSJaYg7AFU4A52HYh8SaDmBsBnpbeJ+kn9LUaSYUlGHDHH+boGIY8b4SJ6BykuliJMHPTgQOLYuhHvy6S1e5ka1R43")
                .append("ywkKL1BMTDragTP2mC0HdFS+tmnAkbML9ydAFXkO+6KsIMK8gg/Y0tWObz3PVuRsRrs+9i4WXwMFPhSoUlSyVlYhKG")
                .append("w3E+Ef+Qjs84+zFXG6gT/w1RdBUf7O96Lm9HBOToE9GuLqG3B0oBnHS593CBnfTS3h8HyqwEfujsTwREmsZnWbOffA")
                .append("NrpgQisesH5gyoWuTHq5y3wzaCKplMTJfaRGwgpkGXHQwYHDPlKy359vFs16s8tnh2BtGJ1y5kDytxGdwMugCt068f")
                .append("mCyaSnzjMEYCTpkbC7uqIDXrsnKqrOJJjmqEUHVwM912lg8ODI8XBxoi7Vi9jn2747yvMDHvI3TPb+zTslt+4RN8hf")
                .append("kgqyJsuUONWCFdhoTZ0z28L46/WXRq6z03mi9AVp5AulJQ6eYAU4p2CIFObGlxtlmGeOPyodVA+SlKW45uXA8NaE59")
                .append("ICbvIN0rkNenqtrIgmKoHw5lvfk95BppgfZXky3mnETQPSX3XLkef5SBJ32Zkrjm/Zl1d6iBgIhJb9EV3pj7/jntH1")
                .append("s+O2Yh7Yh8qQo8DcDeQKp4UK9NiyS3NXLEAeaeNqGrqbiRv1A91FSBKUUdxqnCEnX6rPLvdOFYEZnx9Js+TEnrzL5C")
                .append("TljffwAcfv0r9yZYwwLVWplUywdm0yQ4As6IqkHPfpyJsv9yjPa35qI3IiV/HSa2tQXZA5gUOAlM7cMo9ti94RUiNI")
                .append("QpAA4cs9LDzP9DZFtPUGaamJYfmiL3Hd3S4uuSg6WhFvUgtZ4MSvPy+6EZGD1YFJpbuU/dgwhz0dqNKbHlcLtVy7t3")
                .append("xfknT3lu/KOWLhx+oGKfU88z9wDbrIN3JqzgnBnWRmETLXt/8IMp/ywsxKLt8lxHiJ/ZSw9/t9yd2F398ozrsbXC0n")
                .append("1hUwJIj0/v/SMCM21Y0OHqYL2wkh+83bi3w2xp6kc5ZPNyOgI3NkkH9oHCNfpFcNvBx+zPQu/f8AplVRdxoNusMAAA")
                .append("AASUVORK5CYII=")
                .toString();
    }
}
