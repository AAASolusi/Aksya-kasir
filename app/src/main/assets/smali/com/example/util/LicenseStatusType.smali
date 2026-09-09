.class public final enum Lcom/example/util/LicenseStatusType;
.super Ljava/lang/Enum;
.source "LicenseManager.kt"


# static fields
.field private static final synthetic $VALUES:[Lcom/example/util/LicenseStatusType;
.field public static final enum ACTIVE:Lcom/example/util/LicenseStatusType;
.field public static final enum EXPIRED:Lcom/example/util/LicenseStatusType;
.field public static final enum NEAR_EXPIRY:Lcom/example/util/LicenseStatusType;


# direct methods
.method private static final synthetic $values()[Lcom/example/util/LicenseStatusType;
    .registers 3

    const/4 v0, 0x3

    new-array v0, v0, [Lcom/example/util/LicenseStatusType;

    sget-object v1, Lcom/example/util/LicenseStatusType;->ACTIVE:Lcom/example/util/LicenseStatusType;

    const/4 v2, 0x0

    aput-object v1, v0, v2

    sget-object v1, Lcom/example/util/LicenseStatusType;->NEAR_EXPIRY:Lcom/example/util/LicenseStatusType;

    const/4 v2, 0x1

    aput-object v1, v0, v2

    sget-object v1, Lcom/example/util/LicenseStatusType;->EXPIRED:Lcom/example/util/LicenseStatusType;

    const/4 v2, 0x2

    aput-object v1, v0, v2

    return-object v0
.end method

.method static constructor <clinit>()V
    .registers 3

    new-instance v0, Lcom/example/util/LicenseStatusType;

    const-string v1, "ACTIVE"

    const/4 v2, 0x0

    invoke-direct {v0, v1, v2}, Lcom/example/util/LicenseStatusType;-><init>(Ljava/lang/String;I)V

    sput-object v0, Lcom/example/util/LicenseStatusType;->ACTIVE:Lcom/example/util/LicenseStatusType;

    new-instance v0, Lcom/example/util/LicenseStatusType;

    const-string v1, "NEAR_EXPIRY"

    const/4 v2, 0x1

    invoke-direct {v0, v1, v2}, Lcom/example/util/LicenseStatusType;-><init>(Ljava/lang/String;I)V

    sput-object v0, Lcom/example/util/LicenseStatusType;->NEAR_EXPIRY:Lcom/example/util/LicenseStatusType;

    new-instance v0, Lcom/example/util/LicenseStatusType;

    const-string v1, "EXPIRED"

    const/4 v2, 0x2

    invoke-direct {v0, v1, v2}, Lcom/example/util/LicenseStatusType;-><init>(Ljava/lang/String;I)V

    sput-object v0, Lcom/example/util/LicenseStatusType;->EXPIRED:Lcom/example/util/LicenseStatusType;

    invoke-static {}, Lcom/example/util/LicenseStatusType;->$values()[Lcom/example/util/LicenseStatusType;

    move-result-object v0

    sput-object v0, Lcom/example/util/LicenseStatusType;->$VALUES:[Lcom/example/util/LicenseStatusType;

    return-void
.end method

.method private constructor <init>(Ljava/lang/String;I)V
    .registers 3
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "()V"
        }
    .end annotation

    invoke-direct {p0, p1, p2}, Ljava/lang/Enum;-><init>(Ljava/lang/String;I)V

    return-void
.end method

.method public static valueOf(Ljava/lang/String;)Lcom/example/util/LicenseStatusType;
    .registers 2

    const-class v0, Lcom/example/util/LicenseStatusType;

    invoke-static {v0, p0}, Ljava/lang/Enum;->valueOf(Ljava/lang/Class;Ljava/lang/String;)Ljava/lang/Enum;

    move-result-object v0

    check-cast v0, Lcom/example/util/LicenseStatusType;

    return-object v0
.end method

.method public static values()[Lcom/example/util/LicenseStatusType;
    .registers 1

    sget-object v0, Lcom/example/util/LicenseStatusType;->$VALUES:[Lcom/example/util/LicenseStatusType;

    invoke-virtual {v0}, [Ljava/lang/Object;->clone()Ljava/lang/Object;

    move-result-object v0

    check-cast v0, [Lcom/example/util/LicenseStatusType;

    return-object v0
.end method
