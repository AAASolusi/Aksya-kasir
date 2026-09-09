.class public final Lcom/example/repository/LicenseValidationResult$NotFound;
.super Lcom/example/repository/LicenseValidationResult;
.source "LicenseRepository.kt"


# instance fields
.field private final message:Ljava/lang/String;


# direct methods
.method public constructor <init>()V
    .registers 3

    const/4 v0, 0x0

    const/4 v1, 0x1

    invoke-direct {p0, v0, v1, v0}, Lcom/example/repository/LicenseValidationResult$NotFound;-><init>(Ljava/lang/String;ILkotlin/jvm/internal/DefaultConstructorMarker;)V

    return-void
.end method

.method public constructor <init>(Ljava/lang/String;)V
    .registers 3
    .param p1, "message"    # Ljava/lang/String;

    const-string v0, "message"

    invoke-static {p1, v0}, Lkotlin/jvm/internal/Intrinsics;->checkNotNullParameter(Ljava/lang/Object;Ljava/lang/String;)V

    const/4 v0, 0x0

    invoke-direct {p0, v0}, Lcom/example/repository/LicenseValidationResult;-><init>(Lkotlin/jvm/internal/DefaultConstructorMarker;)V

    iput-object p1, p0, Lcom/example/repository/LicenseValidationResult$NotFound;->message:Ljava/lang/String;

    return-void
.end method

.method public synthetic constructor <init>(Ljava/lang/String;ILkotlin/jvm/internal/DefaultConstructorMarker;)V
    .registers 4

    and-int/lit8 p2, p2, 0x1

    if-eqz p2, :cond_6

    const-string p1, "Kunci lisensi invalid, segera hubungi admin"

    :cond_6
    invoke-direct {p0, p1}, Lcom/example/repository/LicenseValidationResult$NotFound;-><init>(Ljava/lang/String;)V

    return-void
.end method

.method public final getMessage()Ljava/lang/String;
    .registers 2

    iget-object v0, p0, Lcom/example/repository/LicenseValidationResult$NotFound;->message:Ljava/lang/String;

    return-object v0
.end method
