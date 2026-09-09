.class public final Lcom/example/ui/GenericLicenseResult$Success;
.super Lcom/example/ui/GenericLicenseResult;
.source "GenericLicenseLoginScreen.kt"


# instance fields
.field private final expiryDate:Ljava/lang/String;


# direct methods
.method public constructor <init>(Ljava/lang/String;)V
    .registers 3
    .param p1, "expiryDate"    # Ljava/lang/String;

    const-string v0, "expiryDate"

    invoke-static {p1, v0}, Lkotlin/jvm/internal/Intrinsics;->checkNotNullParameter(Ljava/lang/Object;Ljava/lang/String;)V

    const/4 v0, 0x0

    invoke-direct {p0, v0}, Lcom/example/ui/GenericLicenseResult;-><init>(Lkotlin/jvm/internal/DefaultConstructorMarker;)V

    iput-object p1, p0, Lcom/example/ui/GenericLicenseResult$Success;->expiryDate:Ljava/lang/String;

    return-void
.end method

.method public final getExpiryDate()Ljava/lang/String;
    .registers 2

    iget-object v0, p0, Lcom/example/ui/GenericLicenseResult$Success;->expiryDate:Ljava/lang/String;

    return-object v0
.end method
