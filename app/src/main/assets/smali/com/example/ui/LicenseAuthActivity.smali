.class public final Lcom/example/ui/LicenseAuthActivity;
.super Landroidx/activity/ComponentActivity;
.source "LicenseAuthActivity.kt"


# static fields
.field public static final DEFAULT_FIREBASE_URL:Ljava/lang/String; = "https://gpstracking-3c31a-default-rtdb.asia-southeast1.firebasedatabase.app"

.field public static final EXTRA_APP_FOOTER:Ljava/lang/String; = "extra_app_footer"

.field public static final EXTRA_APP_NAME:Ljava/lang/String; = "extra_app_name"

.field public static final EXTRA_APP_SUBTITLE:Ljava/lang/String; = "extra_app_subtitle"

.field public static final EXTRA_FIREBASE_URL:Ljava/lang/String; = "extra_firebase_url"

.field public static final EXTRA_TARGET_ACTIVITY:Ljava/lang/String; = "extra_target_activity"

.field public static final EXTRA_TELEGRAM_URL:Ljava/lang/String; = "extra_telegram_url"


# direct methods
.method public constructor <init>()V
    .registers 1

    invoke-direct {p0}, Landroidx/activity/ComponentActivity;-><init>()V

    return-void
.end method

.method public static final start(Landroid/content/Context;)V
    .registers 2
    .param p0, "context"    # Landroid/content/Context;

    const/4 v0, 0x0

    invoke-static {p0, v0}, Lcom/example/ui/LicenseAuthActivity;->start(Landroid/content/Context;Ljava/lang/Class;)V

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

    const-class v1, Lcom/example/ui/LicenseAuthActivity;

    invoke-direct {v0, p0, v1}, Landroid/content/Intent;-><init>(Landroid/content/Context;Ljava/lang/Class;)V

    if-eqz p1, :cond_17

    invoke-virtual {p1}, Ljava/lang/Class;->getName()Ljava/lang/String;

    move-result-object p1

    const-string v1, "extra_target_activity"

    invoke-virtual {v0, v1, p1}, Landroid/content/Intent;->putExtra(Ljava/lang/String;Ljava/lang/String;)Landroid/content/Intent;

    :cond_17
    instance-of p1, p0, Landroid/app/Activity;

    if-nez p1, :cond_20

    const/high16 p1, 0x10000000

    invoke-virtual {v0, p1}, Landroid/content/Intent;->addFlags(I)Landroid/content/Intent;

    :cond_20
    invoke-virtual {p0, v0}, Landroid/content/Context;->startActivity(Landroid/content/Intent;)V

    return-void
.end method


# virtual methods
.method protected onCreate(Landroid/os/Bundle;)V
    .registers 4
    .param p1, "savedInstanceState"    # Landroid/os/Bundle;

    invoke-super {p0, p1}, Landroidx/activity/ComponentActivity;->onCreate(Landroid/os/Bundle;)V

    return-void
.end method
