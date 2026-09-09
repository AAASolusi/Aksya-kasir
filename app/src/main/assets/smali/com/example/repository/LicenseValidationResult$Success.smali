.class public final Lcom/example/repository/LicenseValidationResult$Success;
.super Lcom/example/repository/LicenseValidationResult;
.source "LicenseRepository.kt"


# instance fields
.field private final expiry:Ljava/lang/String;

.field private final message:Ljava/lang/String;


# direct methods
.method public constructor <init>()V
    .registers 3

    const/4 v0, 0x0

    const/4 v1, 0x3

    invoke-direct {p0, v0, v0, v1, v0}, Lcom/example/repository/LicenseValidationResult$Success;-><init>(Ljava/lang/String;Ljava/lang/String;ILkotlin/jvm/internal/DefaultConstructorMarker;)V

    return-void
.end method

.method public constructor <init>(Ljava/lang/String;Ljava/lang/String;)V
    .registers 4
    .param p1, "message"    # Ljava/lang/String;
    .param p2, "expiry"    # Ljava/lang/String;

    const-string v0, "message"

    invoke-static {p1, v0}, Lkotlin/jvm/internal/Intrinsics;->checkNotNullParameter(Ljava/lang/Object;Ljava/lang/String;)V

    const-string v0, "expiry"

    invoke-static {p2, v0}, Lkotlin/jvm/internal/Intrinsics;->checkNotNullParameter(Ljava/lang/Object;Ljava/lang/String;)V

    const/4 v0, 0x0

    invoke-direct {p0, v0}, Lcom/example/repository/LicenseValidationResult;-><init>(Lkotlin/jvm/internal/DefaultConstructorMarker;)V

    iput-object p1, p0, Lcom/example/repository/LicenseValidationResult$Success;->message:Ljava/lang/String;

    iput-object p2, p0, Lcom/example/repository/LicenseValidationResult$Success;->expiry:Ljava/lang/String;

    return-void
.end method

.method public synthetic constructor <init>(Ljava/lang/String;Ljava/lang/String;ILkotlin/jvm/internal/DefaultConstructorMarker;)V
    .registers 5

    and-int/lit8 p4, p3, 0x1

    if-eqz p4, :cond_6

    const-string p1, "Lisensi valid dan terverifikasi."

    :cond_6
    and-int/lit8 p3, p3, 0x2

    if-eqz p3, :cond_c

    const-string p2, ""

    :cond_c
    invoke-direct {p0, p1, p2}, Lcom/example/repository/LicenseValidationResult$Success;-><init>(Ljava/lang/String;Ljava/lang/String;)V

    return-void
.end method

.method public final getExpiry()Ljava/lang/String;
    .registers 2

    iget-object v0, p0, Lcom/example/repository/LicenseValidationResult$Success;->expiry:Ljava/lang/String;

    return-object v0
.end method

.method public final getMessage()Ljava/lang/String;
    .registers 2

    iget-object v0, p0, Lcom/example/repository/LicenseValidationResult$Success;->message:Ljava/lang/String;

    return-object v0
.end method
