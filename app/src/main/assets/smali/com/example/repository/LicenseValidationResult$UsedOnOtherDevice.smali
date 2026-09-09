.class public final Lcom/example/repository/LicenseValidationResult$UsedOnOtherDevice;
.super Lcom/example/repository/LicenseValidationResult;
.source "LicenseRepository.kt"


# instance fields
.field private final message:Ljava/lang/String;

.field private final registeredHwid:Ljava/lang/String;


# direct methods
.method public constructor <init>(Ljava/lang/String;Ljava/lang/String;)V
    .registers 4
    .param p1, "registeredHwid"    # Ljava/lang/String;
    .param p2, "message"    # Ljava/lang/String;

    const-string v0, "registeredHwid"

    invoke-static {p1, v0}, Lkotlin/jvm/internal/Intrinsics;->checkNotNullParameter(Ljava/lang/Object;Ljava/lang/String;)V

    const-string v0, "message"

    invoke-static {p2, v0}, Lkotlin/jvm/internal/Intrinsics;->checkNotNullParameter(Ljava/lang/Object;Ljava/lang/String;)V

    const/4 v0, 0x0

    invoke-direct {p0, v0}, Lcom/example/repository/LicenseValidationResult;-><init>(Lkotlin/jvm/internal/DefaultConstructorMarker;)V

    iput-object p1, p0, Lcom/example/repository/LicenseValidationResult$UsedOnOtherDevice;->registeredHwid:Ljava/lang/String;

    iput-object p2, p0, Lcom/example/repository/LicenseValidationResult$UsedOnOtherDevice;->message:Ljava/lang/String;

    return-void
.end method

.method public synthetic constructor <init>(Ljava/lang/String;Ljava/lang/String;ILkotlin/jvm/internal/DefaultConstructorMarker;)V
    .registers 5

    and-int/lit8 p3, p3, 0x2

    if-eqz p3, :cond_6

    const-string p2, "Lisensi Key sudah di gunakan di perangkat lain!"

    :cond_6
    invoke-direct {p0, p1, p2}, Lcom/example/repository/LicenseValidationResult$UsedOnOtherDevice;-><init>(Ljava/lang/String;Ljava/lang/String;)V

    return-void
.end method

.method public final getMessage()Ljava/lang/String;
    .registers 2

    iget-object v0, p0, Lcom/example/repository/LicenseValidationResult$UsedOnOtherDevice;->message:Ljava/lang/String;

    return-object v0
.end method

.method public final getRegisteredHwid()Ljava/lang/String;
    .registers 2

    iget-object v0, p0, Lcom/example/repository/LicenseValidationResult$UsedOnOtherDevice;->registeredHwid:Ljava/lang/String;

    return-object v0
.end method
