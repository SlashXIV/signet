// Extension d'édition de Signet : appelle directement le libpdfium.so déjà embarqué par
// io.legere:pdfiumandroid (fonctions exportées mais non exposées par son wrapper JNI).
// Toujours appelé sous le verrou global du wrapper (voir PdfiumEditNative.kt).
#include <jni.h>
#include <dlfcn.h>
#include <errno.h>
#include <math.h>
#include <stddef.h>
#include <stdlib.h>
#include <sys/stat.h>
#include <unistd.h>

typedef void *DOC;
typedef void *PAGE;
typedef void *OBJ;
typedef struct FileWrite {
    int version;
    int (*WriteBlock)(struct FileWrite *self, const void *data, unsigned long size);
    int fd;
} FileWrite;

// Lecture par pread sur le descripteur reçu : rouvrir /proc/self/fd/N échoue sur le stockage partagé
// (contrôle de permission sur le chemin réel).
typedef struct FileAccess {
    unsigned long len;
    int (*GetBlock)(void *param, unsigned long position, unsigned char *buf, unsigned long size);
    void *param;
} FileAccess;

typedef struct Source {
    FileAccess access;
    int fd;
} Source;

#define ERR_LIB (-1)
#define ERR_SOURCE (-2)
#define ERR_IMPORT (-3)
#define ERR_SAVE (-4)
#define ERR_PAGE (-5)
#define ERR_PASSWORD (-6)
#define ERR_ARGS (-7)

static struct {
    int ready;
    DOC (*LoadCustomDocument)(FileAccess *, const char *);
    DOC (*CreateNewDocument)(void);
    int (*ImportPagesByIndex)(DOC, DOC, const int *, unsigned long, int);
    void (*CloseDocument)(DOC);
    int (*GetPageCount)(DOC);
    PAGE (*LoadPage)(DOC, int);
    void (*ClosePage)(PAGE);
    void (*SetRotation)(PAGE, int);
    int (*GetRotation)(PAGE);
    int (*SaveAsCopy)(DOC, FileWrite *, unsigned long);
    unsigned long (*GetLastError)(void);
    float (*GetPageWidthF)(PAGE);
    float (*GetPageHeightF)(PAGE);
    OBJ (*CreateNewPath)(float, float);
    int (*MoveTo)(OBJ, float, float);
    int (*LineTo)(OBJ, float, float);
    int (*SetDrawMode)(OBJ, int, int);
    int (*SetStrokeColor)(OBJ, unsigned, unsigned, unsigned, unsigned);
    int (*SetStrokeWidth)(OBJ, float);
    int (*SetLineJoin)(OBJ, int);
    int (*SetLineCap)(OBJ, int);
    void (*InsertObject)(PAGE, OBJ);
    int (*GenerateContent)(PAGE);
} P;

#define BIND(field, name) if (!(*(void **)&P.field = dlsym(h, name))) return 0

static int bind_pdfium(void) {
    if (P.ready) return 1;
    void *h = dlopen("libpdfium.so", RTLD_NOW);
    if (!h) return 0;
    BIND(LoadCustomDocument, "FPDF_LoadCustomDocument");
    BIND(CreateNewDocument, "FPDF_CreateNewDocument");
    BIND(ImportPagesByIndex, "FPDF_ImportPagesByIndex");
    BIND(CloseDocument, "FPDF_CloseDocument");
    BIND(GetPageCount, "FPDF_GetPageCount");
    BIND(LoadPage, "FPDF_LoadPage");
    BIND(ClosePage, "FPDF_ClosePage");
    BIND(SetRotation, "FPDFPage_SetRotation");
    BIND(GetRotation, "FPDFPage_GetRotation");
    BIND(SaveAsCopy, "FPDF_SaveAsCopy");
    BIND(GetLastError, "FPDF_GetLastError");
    BIND(GetPageWidthF, "FPDF_GetPageWidthF");
    BIND(GetPageHeightF, "FPDF_GetPageHeightF");
    BIND(CreateNewPath, "FPDFPageObj_CreateNewPath");
    BIND(MoveTo, "FPDFPath_MoveTo");
    BIND(LineTo, "FPDFPath_LineTo");
    BIND(SetDrawMode, "FPDFPath_SetDrawMode");
    BIND(SetStrokeColor, "FPDFPageObj_SetStrokeColor");
    BIND(SetStrokeWidth, "FPDFPageObj_SetStrokeWidth");
    BIND(SetLineJoin, "FPDFPageObj_SetLineJoin");
    BIND(SetLineCap, "FPDFPageObj_SetLineCap");
    BIND(InsertObject, "FPDFPage_InsertObject");
    BIND(GenerateContent, "FPDFPage_GenerateContent");
    P.ready = 1;
    return 1;
}

static int write_block(FileWrite *self, const void *data, unsigned long size) {
    const char *p = data;
    while (size > 0) {
        ssize_t n = write(self->fd, p, size);
        if (n < 0 && errno == EINTR) continue;
        if (n <= 0) return 0;
        p += n;
        size -= (unsigned long) n;
    }
    return 1;
}

static int save_to_fd(DOC doc, int fd) {
    FileWrite fw = {1, write_block, fd};
    return P.SaveAsCopy(doc, &fw, 2 /* FPDF_NO_INCREMENTAL */) ? 0 : ERR_SAVE;
}

static int get_block(void *param, unsigned long position, unsigned char *buf, unsigned long size) {
    int fd = ((Source *) param)->fd;
    while (size > 0) {
        ssize_t n = pread(fd, buf, size, (off_t) position);
        if (n < 0 && errno == EINTR) continue;
        if (n <= 0) return 0;
        buf += n;
        position += (unsigned long) n;
        size -= (unsigned long) n;
    }
    return 1;
}

// src doit rester vivant tant que le document est ouvert (PDFium lit à la demande).
static DOC load(JNIEnv *env, Source *src, int fd, jstring jpassword, int *err) {
    struct stat st;
    if (fstat(fd, &st) != 0 || st.st_size <= 0) { *err = ERR_SOURCE; return NULL; }
    src->fd = fd;
    src->access.len = (unsigned long) st.st_size;
    src->access.GetBlock = get_block;
    src->access.param = src;
    const char *pw = jpassword ? (*env)->GetStringUTFChars(env, jpassword, NULL) : NULL;
    DOC doc = P.LoadCustomDocument(&src->access, pw);
    if (!doc) *err = P.GetLastError() == 4 /* FPDF_ERR_PASSWORD */ ? ERR_PASSWORD : ERR_SOURCE;
    if (pw) (*env)->ReleaseStringUTFChars(env, jpassword, pw);
    return doc;
}

// plan : triplets (source, page, quarts de tour ajoutés). Retourne le nombre de pages écrites ou une erreur < 0.
JNIEXPORT jint JNICALL
Java_com_gabrielifrim_signet_core_pdfedit_PdfiumEditNative_compose(
        JNIEnv *env, jobject thiz, jintArray jfds, jobjectArray passwords, jintArray jplan, jint outFd) {
    if (!bind_pdfium()) return ERR_LIB;
    jsize nsrc = (*env)->GetArrayLength(env, jfds);
    jsize nplan = (*env)->GetArrayLength(env, jplan);
    if (nsrc == 0 || nplan == 0 || nplan % 3 != 0) return ERR_ARGS;
    DOC *src = calloc((size_t) nsrc, sizeof(DOC));
    Source *meta = calloc((size_t) nsrc, sizeof(Source));
    jint *fds = (*env)->GetIntArrayElements(env, jfds, NULL);
    int result = 0;
    DOC dest = NULL;
    jint *plan = (*env)->GetIntArrayElements(env, jplan, NULL);
    for (jsize i = 0; i < nsrc && result == 0; i++) {
        jstring pw = (*env)->GetObjectArrayElement(env, passwords, i);
        src[i] = load(env, &meta[i], fds[i], pw, &result);
    }
    if (result == 0 && !(dest = P.CreateNewDocument())) result = ERR_IMPORT;
    int pages = 0;
    for (jsize k = 0; result == 0 && k < nplan; k += 3) {
        int s = plan[k], page = plan[k + 1], turns = plan[k + 2];
        if (s < 0 || s >= nsrc || page < 0 || page >= P.GetPageCount(src[s])) { result = ERR_ARGS; break; }
        if (!P.ImportPagesByIndex(dest, src[s], &page, 1, pages)) { result = ERR_IMPORT; break; }
        if (turns % 4 != 0) {
            PAGE pg = P.LoadPage(dest, pages);
            if (!pg) { result = ERR_PAGE; break; }
            P.SetRotation(pg, ((P.GetRotation(pg) + turns) % 4 + 4) % 4);
            P.ClosePage(pg);
        }
        pages++;
    }
    if (result == 0) result = save_to_fd(dest, outFd);
    (*env)->ReleaseIntArrayElements(env, jplan, plan, JNI_ABORT);
    if (dest) P.CloseDocument(dest);
    for (jsize i = 0; i < nsrc; i++) if (src[i]) P.CloseDocument(src[i]);
    free(src);
    free(meta);
    (*env)->ReleaseIntArrayElements(env, jfds, fds, JNI_ABORT);
    return result == 0 ? pages : result;
}

// Trace des traits à l'encre dans le contenu de la page (visible par tout lecteur, sans /AP).
// strokes : x,y normalisés (0..1, origine en haut à gauche) ; la paire (NaN, NaN) sépare deux traits.
JNIEXPORT jint JNICALL
Java_com_gabrielifrim_signet_core_pdfedit_PdfiumEditNative_stampInk(
        JNIEnv *env, jobject thiz, jint srcFd, jstring password, jint pageIndex,
        jfloatArray jstrokes, jint argb, jfloat widthPt, jint outFd) {
    if (!bind_pdfium()) return ERR_LIB;
    int result = 0;
    Source meta;
    DOC doc = load(env, &meta, srcFd, password, &result);
    if (!doc) return result;
    PAGE page = pageIndex >= 0 && pageIndex < P.GetPageCount(doc) ? P.LoadPage(doc, pageIndex) : NULL;
    if (!page) { P.CloseDocument(doc); return ERR_PAGE; }
    // shortcut: coordonnées dans l'espace non pivoté, MediaBox supposée à l'origine ; à revoir si des PDF réels décalent la signature.
    float w = P.GetPageWidthF(page), h = P.GetPageHeightF(page);
    jsize n = (*env)->GetArrayLength(env, jstrokes);
    jfloat *pts = (*env)->GetFloatArrayElements(env, jstrokes, NULL);
    OBJ obj = NULL;
    for (jsize i = 0; i + 1 < n; i += 2) {
        if (isnan(pts[i])) { if (obj) { P.InsertObject(page, obj); obj = NULL; } continue; }
        float x = pts[i] * w, y = (1.0f - pts[i + 1]) * h;
        if (!obj) {
            obj = P.CreateNewPath(x, y);
            P.SetStrokeColor(obj, (argb >> 16) & 0xFF, (argb >> 8) & 0xFF, argb & 0xFF, (argb >> 24) & 0xFF);
            P.SetStrokeWidth(obj, widthPt);
            P.SetLineCap(obj, 1);
            P.SetLineJoin(obj, 1);
            P.SetDrawMode(obj, 0, 1);
        } else {
            P.LineTo(obj, x, y);
        }
    }
    if (obj) P.InsertObject(page, obj);
    (*env)->ReleaseFloatArrayElements(env, jstrokes, pts, JNI_ABORT);
    if (!P.GenerateContent(page)) result = ERR_PAGE;
    P.ClosePage(page);
    if (result == 0) result = save_to_fd(doc, outFd);
    P.CloseDocument(doc);
    return result;
}
