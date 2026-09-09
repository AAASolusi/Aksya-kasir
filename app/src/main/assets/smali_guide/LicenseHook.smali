.class public final Lcom/example/util/LicenseHook;
.super Ljava/lang/Object;
.source "LicenseHook.kt"


# direct methods
.method public constructor <init>()V
    .registers 1

    .line 10
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method

.method public static final checkLicense(Landroid/app/Activity;)Z
    .registers 4
    .param p0, "activity"    # Landroid/app/Activity;

    const-string v0, "activity"

    invoke-static {p0, v0}, Lkotlin/jvm/internal/Intrinsics;->checkNotNullParameter(Ljava/lang/Object;Ljava/lang/String;)V

    .line 28
    move-object v0, p0

    check-cast v0, Landroid/content/Context;

    invoke-static {v0}, Lcom/example/util/LicenseManager;->isLicensed(Landroid/content/Context;)Z

    move-result v0

    .line 29
    .local v0, "isLicensed":Z
    if-nez v0, :cond_20

    .line 30
    new-instance v1, Landroid/content/Intent;

    move-object v2, p0

    check-cast v2, Landroid/content/Context;

    const-class v3, Lcom/example/ui/LicenseAuthActivity;

    invoke-direct {v1, v2, v3}, Landroid/content/Intent;-><init>(Landroid/content/Context;Ljava/lang/Class;)V

    .line 31
    .local v1, "intent":Landroid/content/Intent;
    invoke-virtual {p0, v1}, Landroid/app/Activity;->startActivity(Landroid/content/Intent;)V

    .line 32
    invoke-virtual {p0}, Landroid/app/Activity;->finish()V

    .line 33
    const/4 v2, 0x0

    return v2

    .line 35
    .end local v1    # "intent":Landroid/content/Intent;
    :cond_20
    const/4 v1, 0x1

    return v1
.end method

.method public static final isLicensed(Landroid/content/Context;)Z
    .registers 2
    .param p0, "context"    # Landroid/content/Context;

    const-string v0, "context"

    invoke-static {p0, v0}, Lkotlin/jvm/internal/Intrinsics;->checkNotNullParameter(Ljava/lang/Object;Ljava/lang/String;)V

    .line 43
    invoke-static {p0}, Lcom/example/util/LicenseManager;->isLicensed(Landroid/content/Context;)Z

    move-result v0

    return v0
.end method

.method public static final requireLicense(Landroid/app/Activity;)V
    .registers 2
    .param p0, "activity"    # Landroid/app/Activity;

    const-string v0, "activity"

    invoke-static {p0, v0}, Lkotlin/jvm/internal/Intrinsics;->checkNotNullParameter(Ljava/lang/Object;Ljava/lang/String;)V

    .line 53
    invoke-static {p0}, Lcom/example/util/LicenseHook;->checkLicense(Landroid/app/Activity;)Z

    .line 54
    return-void
.end method
