.class public final Lcom/example/repository/LicenseValidationResult$Error;
.super Lcom/example/repository/LicenseValidationResult;
.source "LicenseRepository.kt"


# instance fields
.field private final message:Ljava/lang/String;


# direct methods
.method public constructor <init>(Ljava/lang/String;)V
    .registers 3
    .param p1, "message"    # Ljava/lang/String;

    const-string v0, "message"

    invoke-static {p1, v0}, Lkotlin/jvm/internal/Intrinsics;->checkNotNullParameter(Ljava/lang/Object;Ljava/lang/String;)V

    const/4 v0, 0x0

    invoke-direct {p0, v0}, Lcom/example/repository/LicenseValidationResult;-><init>(Lkotlin/jvm/internal/DefaultConstructorMarker;)V

    iput-object p1, p0, Lcom/example/repository/LicenseValidationResult$Error;->message:Ljava/lang/String;

    return-void
.end method

.method public final getMessage()Ljava/lang/String;
    .registers 2

    iget-object v0, p0, Lcom/example/repository/LicenseValidationResult$Error;->message:Ljava/lang/String;

    return-object v0
.end method
