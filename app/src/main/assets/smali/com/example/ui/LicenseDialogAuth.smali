.class public Lcom/example/ui/LicenseDialogAuth;
.super Ljava/lang/Object;
.source "LicenseDialogAuth.java"


# direct methods
.method public constructor <init>()V
    .registers 1

    .prologue
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method

.method public static showIfNeeded(Landroid/app/Activity;)V
    .registers 1
    .param p0, "activity"    # Landroid/app/Activity;

    .prologue
    invoke-static {p0}, Lcom/example/ui/LicenseDialogAuth;->showDialog(Landroid/app/Activity;)V

    return-void
.end method

.method public static showDialog(Landroid/app/Activity;)V
    .registers 1
    .param p0, "activity"    # Landroid/app/Activity;

    .prologue
    # Placeholder for Java compiled smali method
    return-void
.end method
