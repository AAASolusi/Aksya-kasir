.class public final Lcom/example/util/LicenseInfo;
.super Ljava/lang/Object;
.source "LicenseManager.kt"


# instance fields
.field private final expiryDate:Ljava/lang/String;

.field private final remainingDays:Ljava/lang/Long;

.field private final status:Lcom/example/util/LicenseStatusType;


# direct methods
.method public constructor <init>(Lcom/example/util/LicenseStatusType;Ljava/lang/String;Ljava/lang/Long;)V
    .registers 5
    .param p1, "status"    # Lcom/example/util/LicenseStatusType;
    .param p2, "expiryDate"    # Ljava/lang/String;
    .param p3, "remainingDays"    # Ljava/lang/Long;

    const-string v0, "status"

    invoke-static {p1, v0}, Lkotlin/jvm/internal/Intrinsics;->checkNotNullParameter(Ljava/lang/Object;Ljava/lang/String;)V

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Lcom/example/util/LicenseInfo;->status:Lcom/example/util/LicenseStatusType;

    iput-object p2, p0, Lcom/example/util/LicenseInfo;->expiryDate:Ljava/lang/String;

    iput-object p3, p0, Lcom/example/util/LicenseInfo;->remainingDays:Ljava/lang/Long;

    return-void
.end method

.method public final getExpiryDate()Ljava/lang/String;
    .registers 2

    iget-object v0, p0, Lcom/example/util/LicenseInfo;->expiryDate:Ljava/lang/String;

    return-object v0
.end method

.method public final getRemainingDays()Ljava/lang/Long;
    .registers 2

    iget-object v0, p0, Lcom/example/util/LicenseInfo;->remainingDays:Ljava/lang/Long;

    return-object v0
.end method

.method public final getStatus()Lcom/example/util/LicenseStatusType;
    .registers 2

    iget-object v0, p0, Lcom/example/util/LicenseInfo;->status:Lcom/example/util/LicenseStatusType;

    return-object v0
.end method
