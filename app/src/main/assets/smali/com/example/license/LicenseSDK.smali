.class public final Lcom/example/license/LicenseSDK;
.super Ljava/lang/Object;
.source "LicenseSDK.kt"


# static fields
.field public static final DEFAULT_FIREBASE_URL:Ljava/lang/String; = "https://gpstracking-3c31a-default-rtdb.asia-southeast1.firebasedatabase.app"

.field public static final INSTANCE:Lcom/example/license/LicenseSDK;

.field private static final TAG:Ljava/lang/String; = "LicenseSDK"

.field private static isInitialized:Z


# direct methods
.method static constructor <clinit>()V
    .registers 1

    new-instance v0, Lcom/example/license/LicenseSDK;

    invoke-direct {v0}, Lcom/example/license/LicenseSDK;-><init>()V

    sput-object v0, Lcom/example/license/LicenseSDK;->INSTANCE:Lcom/example/license/LicenseSDK;

    return-void
.end method

.method private constructor <init>()V
    .registers 1

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method

.method public static final enforceLicense(Landroid/app/Activity;Lkotlin/jvm/functions/Function0;)V
    .registers 5
    .param p0, "activity"    # Landroid/app/Activity;
    .param p1, "onLicensed"    # Lkotlin/jvm/functions/Function0;
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "(",
            "Landroid/app/Activity;",
            "Lkotlin/jvm/functions/Function0<",
            "Lkotlin/Unit;",
            ">;)V"
        }
    .end annotation

    const-string v0, "activity"

    invoke-static {p0, v0}, Lkotlin/jvm/internal/Intrinsics;->checkNotNullParameter(Ljava/lang/Object;Ljava/lang/String;)V

    const-string v0, "onLicensed"

    invoke-static {p1, v0}, Lkotlin/jvm/internal/Intrinsics;->checkNotNullParameter(Ljava/lang/Object;Ljava/lang/String;)V

    invoke-virtual {p0}, Landroid/app/Activity;->getApplicationContext()Landroid/content/Context;

    move-result-object v0

    const-string v1, "activity.applicationContext"

    invoke-static {v0, v1}, Lkotlin/jvm/internal/Intrinsics;->checkNotNullExpressionValue(Ljava/lang/Object;Ljava/lang/String;)V

    invoke-static {v0}, Lcom/example/util/LicenseManager;->isLicensed(Landroid/content/Context;)Z

    move-result v1

    if-eqz v1, :cond_27

    invoke-static {v0}, Lcom/example/util/LicenseManager;->getSavedLicenseKey(Landroid/content/Context;)Ljava/lang/String;

    move-result-object v1

    if-eqz v1, :cond_27

    invoke-static {v0}, Lcom/example/util/LicenseExpiryManager;->startPeriodicChecker(Landroid/content/Context;)V

    invoke-interface {p1}, Lkotlin/jvm/functions/Function0;->invoke()Ljava/lang/Object;

    return-void

    :cond_27
    invoke-static {p0}, Lcom/example/license/LicenseSDK;->redirectToActivation(Landroid/app/Activity;)V

    return-void
.end method

.method public static final getDeviceHWID(Landroid/content/Context;)Ljava/lang/String;
    .registers 2
    .param p0, "context"    # Landroid/content/Context;

    const-string v0, "context"

    invoke-static {p0, v0}, Lkotlin/jvm/internal/Intrinsics;->checkNotNullParameter(Ljava/lang/Object;Ljava/lang/String;)V

    invoke-static {p0}, Lcom/example/util/LicenseManager;->getDeviceHWID(Landroid/content/Context;)Ljava/lang/String;

    move-result-object v0

    return-object v0
.end method

.method public static final init(Landroid/app/Application;)V
    .registers 3
    .param p0, "application"    # Landroid/app/Application;

    const-string v0, "application"

    invoke-static {p0, v0}, Lkotlin/jvm/internal/Intrinsics;->checkNotNullParameter(Ljava/lang/Object;Ljava/lang/String;)V

    sget-boolean v0, Lcom/example/license/LicenseSDK;->isInitialized:Z

    if-nez v0, :cond_19

    const/4 v0, 0x1

    sput-boolean v0, Lcom/example/license/LicenseSDK;->isInitialized:Z

    move-object v0, p0

    check-cast v0, Landroid/content/Context;

    invoke-static {v0}, Lcom/example/util/LicenseExpiryManager;->startPeriodicChecker(Landroid/content/Context;)V

    const-string v0, "LicenseSDK"

    const-string v1, "LicenseSDK initialized. 24-hour background expiration checker active."

    invoke-static {v0, v1}, Landroid/util/Log;->d(Ljava/lang/String;Ljava/lang/String;)I

    :cond_19
    return-void
.end method

.method public static final isLicensed(Landroid/content/Context;)Z
    .registers 2
    .param p0, "context"    # Landroid/content/Context;

    const-string v0, "context"

    invoke-static {p0, v0}, Lkotlin/jvm/internal/Intrinsics;->checkNotNullParameter(Ljava/lang/Object;Ljava/lang/String;)V

    invoke-static {p0}, Lcom/example/util/LicenseManager;->isLicensed(Landroid/content/Context;)Z

    move-result v0

    return-object v0
.end method

.method public static final redirectToActivation(Landroid/app/Activity;)V
    .registers 4
    .param p0, "activity"    # Landroid/app/Activity;

    const-string v0, "activity"

    invoke-static {p0, v0}, Lkotlin/jvm/internal/Intrinsics;->checkNotNullParameter(Ljava/lang/Object;Ljava/lang/String;)V

    new-instance v0, Landroid/content/Intent;

    move-object v1, p0

    check-cast v1, Landroid/content/Context;

    const-class v2, Lcom/example/ui/LicenseAuthActivity;

    invoke-direct {v0, v1, v2}, Landroid/content/Intent;-><init>(Landroid/content/Context;Ljava/lang/Class;)V

    invoke-virtual {p0, v0}, Landroid/app/Activity;->startActivity(Landroid/content/Intent;)V

    invoke-virtual {p0}, Landroid/app/Activity;->finish()V

    return-void
.end method
