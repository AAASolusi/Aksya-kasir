.class public final Lcom/example/ui/UniversalLicenseActivity;
.super Landroid/app/Activity;
.source "UniversalLicenseActivity.kt"


# static fields
.field public static final DEFAULT_FIREBASE_URL:Ljava/lang/String; = "https://gpstracking-3c31a-default-rtdb.asia-southeast1.firebasedatabase.app"

.field public static final DEFAULT_TELEGRAM_URL:Ljava/lang/String; = "https://t.me/sunriseindonesia1"

.field public static final EXTRA_APP_NAME:Ljava/lang/String; = "extra_app_name"

.field public static final EXTRA_FIREBASE_URL:Ljava/lang/String; = "extra_firebase_url"

.field public static final EXTRA_TARGET_ACTIVITY:Ljava/lang/String; = "extra_target_activity"

.field public static final EXTRA_TELEGRAM_URL:Ljava/lang/String; = "extra_telegram_url"


# direct methods
.method public constructor <init>()V
    .registers 1

    invoke-direct {p0}, Landroid/app/Activity;-><init>()V

    return-void
.end method

.method public static final start(Landroid/content/Context;)V
    .registers 2
    .param p0, "context"    # Landroid/content/Context;

    const/4 v0, 0x0

    invoke-static {p0, v0}, Lcom/example/ui/UniversalLicenseActivity;->start(Landroid/content/Context;Ljava/lang/Class;)V

    return-void
.end method

.method public static final start(Landroid/content/Context;Ljava/lang/Class;)V
    .registers 4
    .param p0, "context"    # Landroid/content/Context;
    .param p1, "targetActivityClass"    # Ljava/lang/Class;
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "(",
            "Landroid/content/Context;",
            "Ljava/lang/Class<",
            "*>;)V"
        }
    .end annotation

    const-string v0, "context"

    invoke-static {p0, v0}, Lkotlin/jvm/internal/Intrinsics;->checkNotNullParameter(Ljava/lang/Object;Ljava/lang/String;)V

    new-instance v0, Landroid/content/Intent;

    const-class v1, Lcom/example/ui/UniversalLicenseActivity;

    invoke-direct {v0, p0, v1}, Landroid/content/Intent;-><init>(Landroid/content/Context;Ljava/lang/Class;)V

    if-eqz p1, :cond_0

    const-string v1, "extra_target_activity"

    invoke-virtual {p1}, Ljava/lang/Class;->getName()Ljava/lang/String;

    move-result-object v1

    invoke-virtual {v0, v1, v1}, Landroid/content/Intent;->putExtra(Ljava/lang/String;Ljava/lang/String;)Landroid/content/Intent;

    :cond_0
    instance-of v1, p0, Landroid/app/Activity;

    if-nez v1, :cond_1

    const/high16 v1, 0x10000000

    invoke-virtual {v0, v1}, Landroid/content/Intent;->addFlags(I)Landroid/content/Intent;

    :cond_1
    invoke-virtual {p0, v0}, Landroid/content/Context;->startActivity(Landroid/content/Intent;)V

    return-void
.end method
