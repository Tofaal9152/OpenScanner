# OpenScanner — CamScanner Native Engine Contract (extracted)

Source: decompiled `com.intsig.camscanner` APK. All paths relative to `jadx_out/sources/`.
JNI binds by symbol name `Java_<pkg>_<Class>_<method>`. Keep package+class+signatures VERBATIM or UnsatisfiedLinkError.

---

## 1. ScannerEngine — full source (`com/intsig/scanner/ScannerEngine.java`)
```java
package com.intsig.scanner;

import android.content.Context;
import android.graphics.Bitmap;
import com.intsig.utils.LogMessage;
import com.intsig.utils.NativeLibLoader;
import java.util.HashMap;

/* JADX INFO: loaded from: classes6.dex */
public class ScannerEngine {
    public static final int ACTIVE_CODE_LEN = 20;

    @Deprecated
    public static final int COLOR_BGRA_8888 = 2;
    public static final int COLOR_BGR_888 = 0;
    public static final int COLOR_FORMAT_YUV420SP12 = 6;
    public static final int COLOR_FORMAT_YUV420SP21 = 7;
    public static final int COLOR_FORMAT_YUV_Y = 5;
    public static final int COLOR_GRAY = 4;

    @Deprecated
    public static final int COLOR_RGB = 0;
    public static final int COLOR_RGBA_8888 = 3;
    public static final int COLOR_RGB_888 = 8;
    public static final int DECODE_WITHOUT_EXIF_ROTATE = 1024;
    public static final int DEFAULT_JPG_QUALITY = 80;
    public static final int DETECT_MODE_ANY = 0;
    public static final int DETECT_MODE_ANY_2 = 10;
    public static final int DETECT_MODE_BIZ_CARD = 1;
    public static final int DETECT_MODE_BIZ_CARD_ANY = 4;
    public static final int DETECT_MODE_BIZ_CARD_TEST = 9;
    public static final int DETECT_MODE_CREDIT_CARD = 3;
    public static final int DETECT_MODE_EXPRESS_BILL = 5;
    public static final int DETECT_MODE_LARGEST = 8;
    public static final int DETECT_MODE_NORMAL = 10;
    public static final int DETECT_MODE_PROJECTOR = 2;
    public static final int ENCODE_WITH_MOZJPG = 128;
    public static final int ENHANCE_MODE_BLACKBOARD = 12;
    public static final int ENHANCE_MODE_BLACKBOARD_REVERSE = 51;
    public static final int ENHANCE_MODE_BLACKWHITE = 19;
    public static final int ENHANCE_MODE_BW = 11;
    public static final int ENHANCE_MODE_BW_2 = 16;
    public static final int ENHANCE_MODE_COLOR = 13;
    public static final int ENHANCE_MODE_COLOR_2 = 15;
    public static final int ENHANCE_MODE_ECONOMY = 2;
    public static final int ENHANCE_MODE_GRAY = 10;
    public static final int ENHANCE_MODE_GRAY_2 = 18;
    public static final int ENHANCE_MODE_LINEAR = 0;
    public static final int ENHANCE_MODE_MAGIC = 1;
    public static final int ENHANCE_MODE_MAGIC_2 = 17;
    public static final int ENHANCE_MODE_MAGIC_LITE = 14;
    public static final int ENHANCE_MODE_MAGIC_WEAK = 20;
    public static final int ENHANCE_MODE_NOTE = 3;
    public static final int IN_PROGRESS_DETECT_RECT = 2;
    public static final int IN_PROGRESS_DEWARP = 3;
    public static final int IN_PROGRESS_ENHANCE = 4;
    public static final int PREGRESS_ADJUST = 6;
    public static final int PREGRESS_DETECT = 2;
    public static final int PREGRESS_DOWNSCALE = 1;
    public static final int PREGRESS_ENHANCE = 4;
    public static final int PREGRESS_SHARP = 5;
    public static final int PREGRESS_TRIM = 3;
    private static final String TAG = "ScannerEngine";
    static HashMap<Integer, Progress> mCallbacks = new HashMap<>();
    static int step = 10;

    static class Progress {
        ScannerProcessListener listener;
        int progress = 0;

        public Progress(ScannerProcessListener scannerProcessListener) {
            this.listener = scannerProcessListener;
        }
    }

    public interface ScannerProcessListener {
        boolean onProcess(int i, int i2);
    }

    public static native int EnableMultiCoreSpeedUp(int i, int i2);

    public static native String GetVersion();

    public static native synchronized int adjustBitmap(int i, Bitmap bitmap, int i2, int i3, int i4);

    public static native int adjustBound(int[] iArr, int[] iArr2, int[] iArr3, int i);

    public static native int adjustImage(int i, String str, int i2, int i3, int i4, String str2, int i5);

    public static native int adjustImageS(int i, int i2, int i3, int i4, int i5);

    public static native int calculateNewSize(int i, int i2, int i3, int[] iArr, int[] iArr2);

    public static native int createEmptyImageS(int i, int i2, int i3);

    public static native int decodeBitmap(Bitmap bitmap);

    public static native int decodeImageData(byte[] bArr, int i);

    public static int decodeImageS(String str) {
        return decodeImageS(str, 0);
    }

    public static native int decodeImageS(String str, int i);

    public static native int decodeYUVImageS(byte[] bArr, int i, int i2, int i3);

    public static native int destroyThreadContext(int i);

    @Deprecated
    public static native int detectBorder(int i, String str, int[] iArr, int i2);

    public static int[] detectBoundLinesFromImageFile3(int i, String str) {
        int[] iArr = new int[8];
        if (detectBorder(i, str, iArr, 10) < 0) {
            return null;
        }
        return iArr;
    }

    public static native int detectColorImageMode(int i, int i2);

    public static int detectImageS(int i, int i2, int[] iArr) {
        return detectImageS(i, i2, iArr, 10);
    }

    public static native int detectImageS(int i, int i2, int[] iArr, int i3);

    public static native int detectYuvImage(int i, byte[] bArr, int i2, int i3, int i4, int[] iArr, int i5);

    public static int drawDewarpProgressImage(int i, Bitmap bitmap, int[] iArr, Bitmap bitmap2, int i2, int i3) {
        return trimBitmap(i, bitmap, iArr, bitmap2, i2, i3);
    }

    public static native int dumpImageS(int i, String str);

    public static int encodeImageS(int i, String str, int i2) {
        return encodeImageS(i, str, i2, true);
    }

    public static native int encodeImageS(int i, String str, int i2, boolean z);

    public static int encodeImageSMoz(int i, String str, int i2, boolean z) {
        return encodeImageS(i, str, i2 | 128, z);
    }

    public static native byte[] encodeImageToMemory(int i, int i2, boolean z);

    public static native int enhanceBitmap(int i, Bitmap bitmap, int i2);

    public static native int enhanceFile(int i, String str, int i2, String str2, int i3);

    public static boolean enhanceImage(int i, Bitmap bitmap, int i2) {
        return enhanceBitmap(i, bitmap, i2) >= 0;
    }

    public static boolean enhanceImageFile(int i, String str, int i2) {
        return enhanceFile(i, str, i2, null, 80) >= 0;
    }

    public static native int enhanceImageS(int i, int i2, int i3);

    public static native int getImageHeight(int i);

    public static native byte[] getImageSPixels(int i);

    public static native long getImageStructPointer(int i);

    public static native int getImageWidth(int i);

    public static native int initEngine(Context context, String str);

    public static int initScannerEngine(Context context, String str) {
        try {
            try {
                return initEngine(context, str);
            } catch (UnsatisfiedLinkError e) {
                LogMessage.m134022o00Oo(TAG, e);
                return -3;
            }
        } catch (UnsatisfiedLinkError unused) {
            NativeLibLoader.loadLibrary("scannercs");
            return initEngine(context, str);
        }
    }

    public static native synchronized int initThreadContext();

    public static native int isValidRect(int[] iArr, int i, int i2);

    public static int[] nativeDewarpImagePlaneForSize(int i, int i2, int i3, int[] iArr) {
        int[] iArr2 = new int[2];
        if (calculateNewSize(i, i2, i3, iArr, iArr2) < 0) {
            return null;
        }
        return iArr2;
    }

    static boolean onProcess(int i, int i2, int i3) {
        Progress progress = mCallbacks.get(Integer.valueOf(i));
        if (progress == null) {
            return true;
        }
        int i4 = i3 / step;
        if (i4 == progress.progress && i3 != 100) {
            return true;
        }
        progress.progress = i4;
        return progress.listener.onProcess(i2, i3);
    }

    public static native int releaseImageS(int i);

    public static native int rotateAndScaleImageS(int i, int i2, float f);

    public static native int scaleImage(String str, int i, float f, int i2, String str2);

    public static native int setLogLevel(int i);

    public static void setProcessDelay(int i) {
        step = i;
    }

    public static int setProcessListener(int i, ScannerProcessListener scannerProcessListener) {
        if (scannerProcessListener != null) {
            mCallbacks.put(Integer.valueOf(i), new Progress(scannerProcessListener));
        } else {
            mCallbacks.remove(Integer.valueOf(i));
        }
        try {
            return setProgress(i, scannerProcessListener != null);
        } catch (UnsatisfiedLinkError e) {
            LogMessage.m134022o00Oo(TAG, e);
            return -1;
        }
    }

    public static native int setProgress(int i, boolean z);

    public static native int trimBitmap(int i, Bitmap bitmap, int[] iArr, Bitmap bitmap2, int i2, int i3);

    public static native int trimFile(int i, String str, int[] iArr, int i2, String str2, int i3, int i4);

    public static int trimFile(int i, String str, int[] iArr, String str2, int i2) {
        return trimFile(i, str, iArr, 10, str2, i2, 0);
    }

    public static boolean trimImageFile(int i, String str) {
        return trimFile(i, str, null, null, 80) >= 0;
    }

    public static int trimImageS(int i, int i2, int[] iArr) {
        return trimImageS(i, i2, iArr, 10, 0);
    }

    public static native int trimImageS(int i, int i2, int[] iArr, int i3, int i4);

    public static native int trimOutImageS(int i, int i2, int[] iArr, int i3);

    public static byte[] trimYuvImage(int i, byte[] bArr, int i2, int i3, int[] iArr, int i4, int i5, int i6) {
        if (bArr == null || iArr == null) {
            return null;
        }
        int iDecodeYUVImageS = decodeYUVImageS(bArr, i2, i3, 0);
        trimImageS(i, iDecodeYUVImageS, iArr, i4, i5);
        return encodeImageToMemory(iDecodeYUVImageS, i6, true);
    }

    public static boolean verifySN(String str, String str2, String str3) {
        if (str3 != null && str3.length() >= 20) {
            try {
                return verifySN(str, str2, str3, 3);
            } catch (UnsatisfiedLinkError unused) {
            }
        }
        return false;
    }

    private static native boolean verifySN(String str, String str2, String str3, int i);

    public static boolean trimImageFile(int i, String str, int[] iArr) {
        return trimFile(i, str, iArr, null, 80) >= 0;
    }
}
```

---

## 2. NativeLibLoader — full source (`com/intsig/utils/NativeLibLoader.java`)
```java
package com.intsig.utils;

import android.annotation.SuppressLint;
import android.app.Application;
import android.content.Context;
import android.os.Build;
import com.getkeepsafe.relinker.ReLinker;
import com.intsig.log.LogUtils;
import java.lang.reflect.Method;
import org.json.JSONObject;

/* JADX INFO: loaded from: classes7.dex */
public class NativeLibLoader {
    private static final String TAG = "NativeLibLoader";
    private static Application sContext;

    @SuppressLint({"DiscouragedPrivateApi"})
    private static Context getContext() {
        Application application = sContext;
        if (application != null) {
            return application;
        }
        try {
            Method declaredMethod = Class.forName("android.app.ActivityThread").getDeclaredMethod("currentApplication", new Class[0]);
            declaredMethod.setAccessible(true);
            Object objInvoke = declaredMethod.invoke(null, new Object[0]);
            if (objInvoke instanceof Application) {
                sContext = (Application) objInvoke;
            }
        } catch (Throwable th) {
            th.printStackTrace();
        }
        return sContext;
    }

    public static void loadLibrary(String str) {
        try {
            System.loadLibrary(str);
            LogUtils.m121846080(TAG, "loadLibrary system load success: " + str);
        } catch (Throwable th) {
            LogUtils.m121846080(TAG, "loadLibrary system load error: " + str + "(" + th + ")");
            Context context = getContext();
            if (context != null) {
                logFailure(str);
                try {
                    ReLinker.m15895o().Oo08(context, str);
                    LogUtils.m121846080(TAG, "loadLibrary relink load success: " + str);
                    logRelinkSuccess(str);
                } catch (Throwable th2) {
                    LogUtils.m121846080(TAG, "relinker load failure: " + str + "(" + th2 + ")");
                    throw new UnsatisfiedLinkError("relinker load failure: " + th2);
                }
            }
        }
    }

    private static void logFailure(String str) {
        JSONObject jSONObject = new JSONObject();
        try {
            String processName = Build.VERSION.SDK_INT >= 28 ? Application.getProcessName() : null;
            jSONObject.put("lib_name", str);
            jSONObject.put("process_name", processName);
        } catch (Exception e) {
            LogUtils.Oo08(TAG, e);
        }
        LogMessage.O8("CSDevelopmentTool", "system_load_failure", jSONObject);
    }

    private static void logRelinkSuccess(String str) {
        JSONObject jSONObject = new JSONObject();
        try {
            String processName = Build.VERSION.SDK_INT >= 28 ? Application.getProcessName() : null;
            jSONObject.put("lib_name", str);
            jSONObject.put("process_name", processName);
        } catch (Exception e) {
            LogUtils.Oo08(TAG, e);
        }
        LogMessage.O8("CSDevelopmentTool", "relink_load_success", jSONObject);
    }
}
```

---

## 3. ScannerUtils — init + pipeline wrappers (`com/intsig/camscanner/scanner/ScannerUtils.java`, 1935 lines)
Key methods (the Kotlin wrapper should mirror these):

### init() — all that is needed to load the engine
```java
    public static void init() {
        try {
            NativeLibLoader.loadLibrary("scannercs");
            ScannerEngine.setLogLevel(2);
            LogUtils.m121851o(TAG, "GetVersion: " + ScannerEngine.GetVersion());
            initSuccess = true;
        } catch (UnsatisfiedLinkError e) {
            LogUtils.Oo08(TAG, e);
        }
        LogUtils.m121851o(TAG, "initSuccess = " + initSuccess);
    }
```

### initThreadContext() — per-operation context (returns int handle; destroy after)
```java
    public static int initThreadContext() {
        int iInitThreadContext;
        try {
            iInitThreadContext = ScannerEngine.initThreadContext();
        } catch (UnsatisfiedLinkError e) {
            LogUtils.Oo08(TAG, e);
            AppUtil.O08000(CsApplication.m6666080oO());
            iInitThreadContext = ScannerEngine.initThreadContext();
        }
        if (CsApplication.m66618O0oOo()) {
            LogUtils.m121846080(TAG, "initThreadContext threadContext=" + iInitThreadContext + " thread name=" + Thread.currentThread().getName());
        }
        return iInitThreadContext;
    }

    public static boolean isEnhanceIndexLegal(int i) {
```

### Pipeline call sites inside ScannerUtils (grep map, use to learn arg usage):
```
171:        return new ClassifyData(OctopusClassifier.getNewSceneClassifyPtr(j, i, arrayList), listToJsonString(arrayList));
176:            return ScannerEngine.adjustBound(iArr, iArr2, iArr3, i);
179:            return PageScanner.adjustRect(iArr, iArr2, iArr3, i, iArr4, iArr5);
190:            if (ScannerEngine.isValidRect(iArr2, iArr[0], iArr[1]) == 0) {
193:                int[] iArrNativeDewarpImagePlaneForSize = ScannerEngine.nativeDewarpImagePlaneForSize(i, iArr[0], iArr[1], iArr2);
273:        return ScannerEngine.decodeImageData(bArr, i | 1024);
281:            return ScannerEngine.decodeImageS(str, i);
295:            ScannerEngine.destroyThreadContext(i);
302:        int iDetectTurnPage = PageScanner.DetectTurnPage(bArr, i, i2, i3, iArr, iArr2);
316:        int iDetectCurveBorder = PageScanner.DetectCurveBorder(imagePtr, iArr, iM111230o8OO00o, new int[iM111230o8OO00o * 8], PreferenceHelper.m111074OO008oO(), iArr2, PreferenceHelper.O0o(), iM398818o8o);
325:        int iInitFingerDetect = MagicEnhancer.initFingerDetect(i);
326:        int iFingerDetectPathOld = MagicEnhancer.fingerDetectPathOld(str, new int[400], new int[1], iInitFingerDetect);
327:        MagicEnhancer.releaseFingerDetect(iInitFingerDetect);
335:        int iDetectFrameBorder = PageScanner.DetectFrameBorder(bArr, i, i2, iArr, iM39871Oooo8o0, 0);
350:        ScannerEngine.releaseImageS(iDecodeImageS);
356:        return ScannerEngine.detectImageS(i, i2, iArr, 10);
362:        float fDetectInvoiceFrameBorder = OctopusClassifier.detectInvoiceFrameBorder(bArr, i, i2, iM39891808);
370:        int iDetectBorderYUV = PageScanner.DetectBorderYUV(bArr, i, i2, iArr, iM39871Oooo8o0, 0);
428:            return MagicEnhancer.deshadowFile(str, str, 1) >= 0;
434:            return ScannerEngine.enhanceImageFile(i, str, i2);
439:        boolean z = (zIsUsingNewMagicDeShadow ? MagicEnhancer.deshadowFileNew(str, str, 3, iM39868OO0o) : MagicEnhancer.deshadowFile2(str, str, 3, iM39868OO0o)) >= 0;
481:                LogUtils.m121846080(TAG, "findCandidateLines res = " + PageScanner.findCandidateLines(ScannerEngine.getImageStructPointer(iDecodeImageS), iArr, iArr2));
486:                ScannerEngine.detectImageS(iInitThreadContext, iDecodeImageS, new int[8], 10);
488:            ScannerEngine.releaseImageS(iDecodeImageS);
542:                            int iIsValidRect = ScannerEngine.isValidRect(iArr3, iArr[0], iArr[1]);
543:                            int[] iArrNativeDewarpImagePlaneForSize = ScannerEngine.nativeDewarpImagePlaneForSize(i2, iArr[0], iArr[1], iArr3);
570:            ScannerEngine.releaseImageS(iDecodeImageS);
604:        int docDirectionPtr = PageScanner.getDocDirectionPtr(j, iM398800O0088o, f);
638:        return ScannerEngine.getImageStructPointer(i);
645:        int iInitSceneClassify = OctopusClassifier.initSceneClassify(ABUtils.m133405808());
664:        OctopusClassifier.releaseSceneClassify(iInitSceneClassify);
677:        int iInitMultimodalClassify = OctopusClassifier.initMultimodalClassify(absolutePath, ABUtils.m133405808());
696:        OctopusClassifier.releaseMultimodalClassify(iInitMultimodalClassify);
742:            return new int[]{ScannerEngine.getImageWidth(i), ScannerEngine.getImageHeight(i)};
763:    public static PageSceneResult getTaxonomyPageScene(final long j, @NonNull final ArrayList<OctopusClassifier.OcrLine> arrayList) {
784:        int iInitTaxonomy = OctopusClassifier.initTaxonomy(absolutePath, ABUtils.m133405808(), useOverSeasModel);
803:        OctopusClassifier.releaseTaxonomy(iInitTaxonomy, useOverSeasModel);
833:            ScannerEngine.setLogLevel(2);
834:            LogUtils.m121851o(TAG, "GetVersion: " + ScannerEngine.GetVersion());
845:            iInitThreadContext = ScannerEngine.initThreadContext();
849:            iInitThreadContext = ScannerEngine.initThreadContext();
975:    public static String listToJsonString(ArrayList<OctopusClassifier.SceneResult> arrayList) {
977:        for (OctopusClassifier.SceneResult sceneResult : arrayList) {
990:    public static String listToJsonStringWithFeat(ArrayList<OctopusClassifier.SceneResult> arrayList) {
992:        for (OctopusClassifier.SceneResult sceneResult : arrayList) {
1105:        return new ClassifyData(OctopusClassifier.getNewSceneClassifyPtr(j, i, arrayList), listToJsonString(arrayList));
1123:        int newMultimodalClassifyPtr = OctopusClassifier.getNewMultimodalClassifyPtr(j, arrayList, i, arrayList2);
1155:        float fDocumentRadarPath = OctopusClassifier.documentRadarPath(str, i);
1168:        float fDocumentRadarPtr = OctopusClassifier.documentRadarPtr(imagePtr, i);
1183:            ScannerEngine.releaseImageS(i);
1201:        PageScanner.rotateDirectionPath(str, i2);
1213:        int iDumpImageS = ScannerEngine.dumpImageS(i, str);
1219:        return MagicEnhancer.ImageSilverBulletFile(str, str2, i, z ? 1 : 0, i2);
1233:            ScannerEngine.scaleImage(str, i, f, 80, str2);
1238:        ScannerEngine.scaleImage(str, 0, f, 80, null);
1263:            int iDewarpImgBitmapNew = PageScanner.DewarpImgBitmapNew(bitmap, iM39885O);
1283:        int iDewarpImgPtrInplaceNew = PageScanner.DewarpImgPtrInplaceNew(getImagePtr(i), iM39882O00);
1294:        int iDewarpImagePosFile = PageScanner.DewarpImagePosFile(str, iArr, str2, true);
1323:        int iRotateAndScaleImageS = ScannerEngine.rotateAndScaleImageS(iDecodeImageS, i2, 1.0f);
1338:        return new ClassifyData(OctopusClassifier.getTaxonomyClassifyPtr(j, arrayList, i, arrayList2, useOverSeasModel), listToJsonStringWithFeat(arrayList2));
1342:        return z ? ScannerEngine.encodeImageSMoz(i, str, i2, z2) : ScannerEngine.encodeImageS(i, str, i2, z2);
1412:            return MagicEnhancer.deshadowImagePtr(ScannerEngine.getImageStructPointer(i2), i4);
1426:            long imageStructPointer = ScannerEngine.getImageStructPointer(i2);
1430:                iDeshadowImagePtr2 = MagicEnhancer.deshadowImagePtrNew(imageStructPointer, i6, iM39884O8o08O);
1432:                iDeshadowImagePtr2 = MagicEnhancer.deshadowImagePtr2(imageStructPointer, i6, iM39884O8o08O);
1446:        return ScannerEngine.enhanceImageS(i, i2, i3);
1537:                        int iDewarpImgFileNew = PageScanner.DewarpImgFileNew(str, str2, iM39882O00);
1570:        int docDirectionPath = PageScanner.getDocDirectionPath(str, iM398800O0088o, DirectionDetectUtils.O8());
1584:            int iDeshadowBitmap = MagicEnhancer.deshadowBitmap(bitmap, i3);
1597:            return ScannerEngine.enhanceImage(i, bitmap, i2);
1605:            iDeshadowBitmap2 = MagicEnhancer.deshadowBitmapNew(bitmap, i5, iM39868OO0o);
1607:            iDeshadowBitmap2 = MagicEnhancer.deshadowBitmap2(bitmap, i5, iM39868OO0o);
1647:                                iTrimBitmap = PageScanner.CurveCropDewarpImagePos2(bitmapM1339520000OOO, iArrM134086OO0o0, iM39882O00, iM398818o8o, true);
1650:                                iTrimBitmap = PageScanner.CropDewarpImagePos2(bitmapM1339520000OOO, iArrM134086OO0o0, iM39882O00, false);
1652:                                iTrimBitmap = PageScanner.CropDewarpImagePos(bitmapM1339520000OOO, iArrM134086OO0o0, iM39882O00, false);
1670:                            iTrimBitmap = PageScanner.CurveCropDewarpImagePos2(bitmapOo08, iArr, iM39882O01, iM398818o8o2, true);
1673:                            iTrimBitmap = PageScanner.CropDewarpImagePos2(bitmapOo08, iArr, iM39882O01, false);
1675:                            iTrimBitmap = PageScanner.CropDewarpImagePos(bitmapOo08, iArr, iM39882O01, false);
1693:                    iTrimBitmap = PageScanner.DewarpImagePos(bitmap3, iArr, false);
1695:                    iTrimBitmap = ScannerEngine.trimBitmap(i, bitmap, iArr, bitmap3, 1, 1);
1721:        int iInitFingerDetect = MagicEnhancer.initFingerDetect(i2);
1722:        int iFingerDetectPtrOld = MagicEnhancer.fingerDetectPtrOld(imagePtr, new int[400], new int[1], iInitFingerDetect);
1723:        MagicEnhancer.releaseFingerDetect(iInitFingerDetect);
1735:        long imageStructPointer = ScannerEngine.getImageStructPointer(i);
1744:        int iDetectBorder = PageScanner.DetectBorder(imageStructPointer, iArr, i2, 0);
1794:                    iCropDewarpImagePosPtrInplace = PageScanner.CurveCropDewarpImagePosPtrInplace(getImagePtr(i2), borders, iM39882O00, true, trimParam.getNumConnectPoints(), trimParam.getCurveBorder());
1800:                            long imageStructPointer = ScannerEngine.getImageStructPointer(i2);
1801:                            LogUtils.m121846080(TAG, "ScannerUtil trimImageS with surfaceCorrection BEFORE width = " + ScannerEngine.getImageWidth(i2) + " height=" + ScannerEngine.getImageHeight(i2));
1804:                                LogUtils.m121846080(TAG, "ScannerUtil trimImageS with surfaceCorrection AFTER width = " + ScannerEngine.getImageWidth(i2) + " height=" + ScannerEngine.getImageHeight(i2));
1814:                                iTrimImageS = PageScanner.DewarpImagePosPtrInplace(ScannerEngine.getImageStructPointer(i2), borders, zIsUsingBigImage);
1817:                                iTrimImageS = ScannerEngine.trimImageS(i, i2, borders, 10, 0);
1833:                        iCropDewarpImagePosPtrInplace = PageScanner.CurveCropDewarpImagePosPtrInplace2(getImagePtr(i2), borders, iM39882O01, iM398818o8o, true);
1836:                        iCropDewarpImagePosPtrInplace = PageScanner.CropDewarpImagePosPtrInplace2(getImagePtr(i2), borders, iM39882O01, zIsUsingBigImage);
1838:                        iCropDewarpImagePosPtrInplace = PageScanner.CropDewarpImagePosPtrInplace(getImagePtr(i2), borders, iM39882O01, zIsUsingBigImage);
1874:        int iDetectCurveBorder = PageScanner.DetectCurveBorder(imagePtr, iArr, iM111230o8OO00o, new int[iM111230o8OO00o * 8], PreferenceHelper.m111074OO008oO(), iArr2, PreferenceHelper.O0o(), iM398818o8o);
1876:        ScannerEngine.releaseImageS(iDecodeImageS);
1907:    public static PageSceneResult getPageScene(final long j, boolean z, @Nullable String str, boolean z2, @NonNull final ArrayList<OctopusClassifier.OcrLine> arrayList) {
1924:        return ScannerEngine.detectImageS(i, i2, iArr, 10);
1931:        int iDetectCurveBorderYUV = PageScanner.DetectCurveBorderYUV(bArr, i, i2, iArr, iM111230o8OO00o, new int[iM111230o8OO00o * 8], i3, iArr2, PreferenceHelper.O0o(), iM398818o8o);
```

---

## 4. Verify.java — premium LICENSE gate (`com/intsig/camscanner/app/Verify.java`) — DROP for offline clone
```java
package com.intsig.camscanner.app;

import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.preference.PreferenceManager;
import android.text.TextUtils;
import com.intsig.camscanner.R;
import com.intsig.comm.account_data.AccountHelper;
import com.intsig.log.LogUtils;
import com.intsig.scanner.ScannerEngine;
import com.intsig.tianshu.UUID;
import com.intsig.utils.AppInstallerUtil;
import com.intsig.utils.ApplicationHelper;
import com.intsig.utils.DeviceUtil;
import com.intsig.utils.PreferenceUtil;

/* JADX INFO: loaded from: classes11.dex */
public class Verify {

    /* JADX INFO: renamed from: 〇080, reason: contains not printable characters */
    public static boolean f25074080 = false;

    public static boolean O8() {
        return AccountHelper.m1134948O08();
    }

    public static void Oo08(Context context, boolean z) {
        if (z) {
            AppActivateUtils.m37763o0(true);
            AppUtil.m37812o88OO08(context);
        }
    }

    /* JADX INFO: renamed from: o〇0, reason: contains not printable characters */
    public static boolean m38206o0(Context context) {
        if (context == null) {
            LogUtils.m121846080("Verify", "context == null");
            return false;
        }
        if (!AppInstallerUtil.m133589o(context)) {
            LogUtils.m121846080("Verify", "not isGooglePlayInstall");
            return false;
        }
        String upperCase = m38209o(context).replace("-", "").toUpperCase();
        String string = context.getString(R.string.key_app_id);
        boolean zVerifySN = ScannerEngine.verifySN(string, string, upperCase);
        if (!zVerifySN) {
            string = context.getString(R.string.key_app_hd_id);
            zVerifySN = ScannerEngine.verifySN(string, string, upperCase);
        }
        f25074080 = zVerifySN;
        LogUtils.m121846080("Verify", "IS_LICENSE_INSTALLED = " + f25074080 + " result:" + zVerifySN + " app:" + string + " license：" + upperCase);
        return zVerifySN;
    }

    /* JADX INFO: renamed from: 〇080, reason: contains not printable characters */
    public static String m38207080() {
        String prefix = "";
        String strM134106O8o08O = PreferenceUtil.m134097888().m134106O8o08O("DeviceId", "");
        LogUtils.m121851o("Verify", "ScannerApplication SharedPreferences DeviceId = " + strM134106O8o08O);
        if (DeviceUtil.m13377800(strM134106O8o08O)) {
            return strM134106O8o08O;
        }
        String strM133789888 = DeviceUtil.m133789888(ApplicationHelper.f156843o8);
        LogUtils.m121851o("Verify", "ScannerApplication TELEPHONY_SERVICE DeviceId = " + strM133789888);
        if (!DeviceUtil.m13377800(strM133789888)) {
            try {
                strM133789888 = DeviceUtil.Oo08(ApplicationHelper.f156843o8);
                prefix = DeviceIdType.AID.getPrefix();
                LogUtils.m121851o("Verify", "ScannerApplication Secure.ANDROID_ID DeviceId = " + strM133789888);
            } catch (Exception e) {
                LogUtils.Oo08("Verify", e);
            }
        }
        if (!DeviceUtil.m13377800(strM133789888)) {
            prefix = DeviceIdType.UID.getPrefix();
            strM133789888 = UUID.m130264o00Oo();
        }
        String upperCase = (prefix + strM133789888).toUpperCase();
        PreferenceUtil.m134097888().m134105O888o0o("DeviceId", upperCase);
        return upperCase;
    }

    /* JADX INFO: renamed from: 〇o00〇〇Oo, reason: contains not printable characters */
    public static String m38208o00Oo() {
        String strM130264o00Oo;
        String prefix = "";
        try {
            strM130264o00Oo = DeviceUtil.Oo08(ApplicationHelper.f156843o8);
            try {
                prefix = DeviceIdType.AID.getPrefix();
            } catch (Exception e) {
                e = e;
                LogUtils.Oo08("Verify", e);
            }
        } catch (Exception e2) {
            e = e2;
            strM130264o00Oo = "";
        }
        if (!DeviceUtil.m13377800(strM130264o00Oo)) {
            prefix = DeviceIdType.UID.getPrefix();
            strM130264o00Oo = UUID.m130264o00Oo();
        }
        String upperCase = (prefix + strM130264o00Oo).toUpperCase();
        LogUtils.m121851o("Verify", "getDeviceIdNew id = " + upperCase);
        return upperCase;
    }

    /* JADX INFO: renamed from: 〇o〇, reason: contains not printable characters */
    private static String m38209o(Context context) {
        Uri[] uriArr = {Uri.parse("content://com.intsig.provider.Lic.CamScanner/"), Uri.parse("content://com.intsig.provider.License.CamScanner/"), Uri.parse("content://com.intsig.provider.Lic.CamScannerHD/")};
        String string = null;
        for (int i = 0; i < 3; i++) {
            try {
                Cursor cursorQuery = context.getContentResolver().query(uriArr[i], new String[]{"license"}, null, null, null);
                if (cursorQuery != null) {
                    if (cursorQuery.moveToFirst()) {
                        string = cursorQuery.getString(0);
                    }
                    cursorQuery.close();
                }
                if (!TextUtils.isEmpty(string)) {
                    return string;
                }
            } catch (Exception e) {
                LogUtils.Oo08("Verify", e);
            }
        }
        return "abc";
    }

    /* JADX INFO: renamed from: 〇〇888, reason: contains not printable characters */
    public static boolean m38210888(String str, String str2, String str3, Context context) {
        if (TextUtils.isEmpty(str) || str3 == null) {
            return false;
        }
        String upperCase = str3.trim().replace("-", "").replace("_", "").toUpperCase();
        boolean zVerifySN = ScannerEngine.verifySN(str, str2, upperCase);
        if (!zVerifySN) {
            zVerifySN = ScannerEngine.verifySN("000000000000000", str2, upperCase);
        }
        if (zVerifySN) {
            PreferenceManager.getDefaultSharedPreferences(context).edit().putString("license", upperCase).apply();
        }
        return zVerifySN;
    }
}
```

---

## 5. AppActivateUtils — ONLINE activation (`com/intsig/camscanner/app/AppActivateUtils.java`) — DROP
Activates via server; irrelevant to offline scanning. Core line:
```java
    /* JADX INFO: renamed from: 〇o00〇〇Oo, reason: contains not printable characters */
    public static String m37765o00Oo(Context context, String str) throws Throwable {
        HttpURLConnection httpURLConnectionM120498080;
        StringBuilder sb = new StringBuilder();
        sb.append("M=" + ApplicationHelper.m133597o0());
        sb.append("&P=" + context.getString(R.string.key_app_id));
        sb.append("&L=20");
        sb.append("&S=" + str);
        String str2 = "https://auth.intsig.net/GenKey/ActivateBySerialNo?" + sb.toString();
        LogUtils.m121846080("AppActivateUtils", "activateByServer url is\n " + str2);
        ?? r0 = 0;
        str = null;
        String str3 = null;
        try {
            try {
                httpURLConnectionM120498080 = HttpsUtil.m120498080(new URL(str2));
                try {
                    int responseCode = httpURLConnectionM120498080.getResponseCode();
                    LogUtils.m121846080("AppActivateUtils", "response code is  " + responseCode);
                    if (responseCode == 200) {
                        byte[] bArr = new byte[40];
                        String str4 = new String(bArr, 0, httpURLConnectionM120498080.getInputStream().read(bArr));
                        LogUtils.m121846080("AppActivateUtils", "license is " + str4);
                        if (ScannerEngine.verifySN(ApplicationHelper.m133597o0(), context.getString(R.string.key_app_id), str4)) {
                            CsApplication.oo(true);
                            PreferenceUtil.m134097888().m134105O888o0o("license", str4);
                            str3 = str4;
                        }
                    }
                    httpURLConnectionM120498080.disconnect();
                    return str3;
```

---

## 6. VERDICT — what the engine needs to run offline

**To scan, the engine needs ONLY:**
1. `NativeLibLoader.loadLibrary("scannercs")` → loads `libscannercs.so` (uses `System.loadLibrary`, falls back to ReLinker — dependency `com.getkeepsafe.relinker:relinker`).
2. `ScannerEngine.initThreadContext()` → returns an `int` context handle.
3. Pipeline calls: `decodeImageS` → `detectBorder`/`detectImageS` → `trimImageS`/`trimOutImageS` → `enhanceImageS`/`enhanceImage` (mode = `ENHANCE_MODE_*`) → `encodeImageS`/`encodeImageToMemory`.
4. `ScannerEngine.destroyThreadContext(ctx)` + `releaseImageS(img)` to free.

**`verifySN` / `initEngine` are NOT in the scan path.** `verifySN` is the premium/paid-license check only:
- Reads a device license from ContentProvider `content://com.intsig.provider.Lic.CamScanner/` (the old paid "CamScanner License" companion app) or from server `https://auth.intsig.net/GenKey/ActivateBySerialNo`.
- Gates premium features, NOT basic scanning. Both are ONLINE/companion-app bound → **dropped** per offline-only scope.

**One empirical risk to verify, do not assume:** the native lib MAY watermark or degrade output when unlicensed. First Android milestone must scan a real page and inspect the output JPEG/PDF for a watermark or size cap. If watermarked, investigate whether a native flag/state toggles it; report findings before building full UI.

## 7. Native libs to bundle — EXACT list (resolved via `llvm-readelf -d`, arm64-v8a only)

Dependency closure of the scan+enhance pipeline. `libc++_shared.so` is NOT needed — the engine libs statically link libc++. System libs (`libc/libm/libdl/liblog/libz/libjnigraphics/libandroid`) are provided by Android, NOT bundled.

**Dependency tree (non-system NEEDED only):**
```
libscannercs.so      -> libmainstone.so
libmainstone.so      -> (leaf)
libenhance4draft.so  -> libopencv.so, libscannercs.so, libmainstone.so
libpagescanner.so    -> libopencv.so, libMNN.so
libimageprocessor.so -> libopencv.so, libncnn.so, libMNN.so
libmagicenhancer.so  -> libopencv.so, libncnn.so, libMNN.so, libCVNN.so
libnbitmap.so        -> libshadowhook.so
libopencv.so / libncnn.so / libMNN.so / libCVNN.so / libshadowhook.so -> (leaf)
```

**Copy these 12 `.so` into `androidMain/jniLibs/arm64-v8a/`:**
```
libscannercs.so
libmainstone.so
libenhance4draft.so
libpagescanner.so
libimageprocessor.so
libmagicenhancer.so
libnbitmap.so
libopencv.so
libncnn.so
libMNN.so
libCVNN.so
libshadowhook.so
```
Use `libshadowhook.so` (not the no-op `libshadowhook_nothing.so`).

**Minimal core** (only `ScannerEngine` decode/detect/trim/encode, no MagicEnhancer/PageScanner): just `libscannercs.so` + `libmainstone.so`. Add the rest as you wire enhance/detect features.

Extract:
```
unzip -q -j split_config.arm64_v8a.apk 'lib/arm64-v8a/*.so' -d <tmp>
# then copy the 12 files above into androidMain/jniLibs/arm64-v8a/
```
Re-verify after adding features: `llvm-readelf -d <lib>.so | grep NEEDED` (NDK path: `$ANDROID_HOME/ndk/<ver>/toolchains/llvm/prebuilt/<host>/bin/llvm-readelf`).

## 8. JNI classes to reproduce VERBATIM (package + name + signatures)
| Class | Package | Lib |
|---|---|---|
| ScannerEngine | com.intsig.scanner | libscannercs.so |
| Enhance4DraftEngine | com.intsig.scanner | libenhance4draft.so |
| PageScanner | com.intsig.nativelib | libpagescanner.so |
| ImageProcessor | com.intsig.nativelib | libimageprocessor.so |
| MagicEnhancer | com.intsig.nativelib | libmagicenhancer.so |
| NBitmapEngine | com.intsig.nbitmap | libnbitmap.so |

Copy each class's `native` declarations exactly from `jadx_out/sources/<pkg path>/<Class>.java`. JNI resolves `Java_<pkg>_<Class>_<method>` by name — any rename = `UnsatisfiedLinkError`.
