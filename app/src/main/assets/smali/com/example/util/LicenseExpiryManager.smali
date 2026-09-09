.class public final Lcom/example/util/LicenseExpiryManager;
.super Ljava/lang/Object;
.source "LicenseExpiryManager.kt"


# static fields
.field public static final CHECK_INTERVAL_MS:J = 0x5265c00L

.field public static final INSTANCE:Lcom/example/util/LicenseExpiryManager;

.field private static final TAG:Ljava/lang/String; = "LicenseExpiryManager"


# direct methods
.method static constructor <clinit>()V
    .registers 1

    new-instance v0, Lcom/example/util/LicenseExpiryManager;

    invoke-direct {v0}, Lcom/example/util/LicenseExpiryManager;-><init>()V

    sput-object v0, Lcom/example/util/LicenseExpiryManager;->INSTANCE:Lcom/example/util/LicenseExpiryManager;

    return-void
.end method

.method private constructor <init>()V
    .registers 1

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method

.method public static final checkAndEnforceExpiry(Landroid/content/Context;)Z
    .registers 3
    .param p0, "context"    # Landroid/content/Context;

    const-string v0, "context"

    invoke-static {p0, v0}, Lkotlin/jvm/internal/Intrinsics;->checkNotNullParameter(Ljava/lang/Object;Ljava/lang/String;)V

    invoke-static {p0}, Lcom/example/util/LicenseManager;->isLicensed(Landroid/content/Context;)Z

    move-result v0

    if-nez v0, :cond_15

    const-string v0, "LicenseExpiryManager"

    const-string v1, "License expired or revoked! Expiry date reached. Triggering navigation to login."

    invoke-static {v0, v1}, Landroid/util/Log;->w(Ljava/lang/String;Ljava/lang/String;)I

    const/4 v0, 0x0

    return v0

    :cond_15
    const/4 v0, 0x1

    return v0
.end method

.method public static final startPeriodicChecker(Landroid/content/Context;)V
    .registers 3
    .param p0, "context"    # Landroid/content/Context;

    const-string v0, "context"

    invoke-static {p0, v0}, Lkotlin/jvm/internal/Intrinsics;->checkNotNullParameter(Ljava/lang/Object;Ljava/lang/String;)V

    const-wide/32 v0, 0x5265c00

    invoke-static {p0, v0, v1}, Lcom/example/util/LicenseExpiryManager;->startPeriodicChecker(Landroid/content/Context;J)V

    return-void
.end method

.method public static final startPeriodicChecker(Landroid/content/Context;J)V
    .registers 5
    .param p0, "context"    # Landroid/content/Context;
    .param p1, "intervalMs"    # J

    const-string v0, "context"

    invoke-static {p0, v0}, Lkotlin/jvm/internal/Intrinsics;->checkNotNullParameter(Ljava/lang/Object;Ljava/lang/String;)V

    const-string v0, "LicenseExpiryManager"

    const-string v1, "Starting periodic license expiration checker (24h loop active)"

    invoke-static {v0, v1}, Landroid/util/Log;->d(Ljava/lang/String;Ljava/lang/String;)I

    invoke-static {p0}, Lcom/example/util/LicenseExpiryManager;->checkAndEnforceExpiry(Landroid/content/Context;)Z

    return-void
.end method

.method public static final stopPeriodicChecker()V
    .registers 0

    return-void
.end method
