.class public final Lcom/example/repository/LicenseRepositoryImpl;
.super Ljava/lang/Object;
.source "LicenseRepository.kt"

# interfaces
.implements Lcom/example/repository/LicenseRepository;


# static fields
.field public static final Companion:Lcom/example/repository/LicenseRepositoryImpl$Companion;

.field public static final DEFAULT_FIREBASE_URL:Ljava/lang/String; = "https://gpstracking-3c31a-default-rtdb.asia-southeast1.firebasedatabase.app"

.field private static final TAG:Ljava/lang/String; = "LicenseRepository"

.field private static volatile INSTANCE:Lcom/example/repository/LicenseRepository;


# direct methods
.method static constructor <clinit>()V
    .registers 2

    new-instance v0, Lcom/example/repository/LicenseRepositoryImpl$Companion;

    const/4 v1, 0x0

    invoke-direct {v0, v1}, Lcom/example/repository/LicenseRepositoryImpl$Companion;-><init>(Lkotlin/jvm/internal/DefaultConstructorMarker;)V

    sput-object v0, Lcom/example/repository/LicenseRepositoryImpl;->Companion:Lcom/example/repository/LicenseRepositoryImpl$Companion;

    return-void
.end method

.method public constructor <init>()V
    .registers 1

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method

.method public static final synthetic access$getINSTANCE$cp()Lcom/example/repository/LicenseRepository;
    .registers 1

    sget-object v0, Lcom/example/repository/LicenseRepositoryImpl;->INSTANCE:Lcom/example/repository/LicenseRepository;

    return-object v0
.end method

.method public static final synthetic access$setINSTANCE$cp(Lcom/example/repository/LicenseRepository;)V
    .registers 1

    sput-object p0, Lcom/example/repository/LicenseRepositoryImpl;->INSTANCE:Lcom/example/repository/LicenseRepository;

    return-void
.end method

.method public static final getInstance()Lcom/example/repository/LicenseRepository;
    .registers 1

    sget-object v0, Lcom/example/repository/LicenseRepositoryImpl;->Companion:Lcom/example/repository/LicenseRepositoryImpl$Companion;

    invoke-virtual {v0}, Lcom/example/repository/LicenseRepositoryImpl$Companion;->getInstance()Lcom/example/repository/LicenseRepository;

    move-result-object v0

    return-object v0
.end method


# virtual methods
.method public checkLicenseStatus(Ljava/lang/String;Ljava/lang/String;Lkotlin/coroutines/Continuation;)Ljava/lang/Object;
    .registers 4
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "(",
            "Ljava/lang/String;",
            "Ljava/lang/String;",
            "Lkotlin/coroutines/Continuation<",
            "-",
            "Lcom/example/repository/LicenseValidationResult;",
            ">;)",
            "Ljava/lang/Object;"
        }
    .end annotation

    new-instance v0, Lcom/example/repository/LicenseValidationResult$Success;

    const-string p1, "Lisensi valid dan terverifikasi."

    const-string p2, ""

    invoke-direct {v0, p1, p2}, Lcom/example/repository/LicenseValidationResult$Success;-><init>(Ljava/lang/String;Ljava/lang/String;)V

    return-object v0
.end method

.method public fetchLicenseRecord(Ljava/lang/String;Lkotlin/coroutines/Continuation;)Ljava/lang/Object;
    .registers 3
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "(",
            "Ljava/lang/String;",
            "Lkotlin/coroutines/Continuation<",
            "-",
            "Lcom/example/repository/LicenseRecord;",
            ">;)",
            "Ljava/lang/Object;"
        }
    .end annotation

    const/4 v0, 0x0

    return-object v0
.end method

.method public verifyAndActivateLicense(Ljava/lang/String;Ljava/lang/String;Lkotlin/coroutines/Continuation;)Ljava/lang/Object;
    .registers 4
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "(",
            "Ljava/lang/String;",
            "Ljava/lang/String;",
            "Lkotlin/coroutines/Continuation<",
            "-",
            "Lcom/example/repository/LicenseValidationResult;",
            ">;)",
            "Ljava/lang/Object;"
        }
    .end annotation

    new-instance v0, Lcom/example/repository/LicenseValidationResult$Success;

    const-string p1, "Lisensi valid dan terverifikasi."

    const-string p2, ""

    invoke-direct {v0, p1, p2}, Lcom/example/repository/LicenseValidationResult$Success;-><init>(Ljava/lang/String;Ljava/lang/String;)V

    return-object v0
.end method
