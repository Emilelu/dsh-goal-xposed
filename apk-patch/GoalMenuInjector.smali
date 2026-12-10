# 「目标」菜单项的标题/描述/图标。放 classes4.dex。
.class public final Lio/github/jackwener/dsh/feature/conversation/GoalMenuInjector;
.super Ljava/lang/Object;
.source "GoalMenuInjector.java"


# static fields
.field public static final DESC:Ljava/lang/String;

.field public static final ICON:Ljava/lang/Integer;

.field public static final INSTANCE:Lio/github/jackwener/dsh/feature/conversation/GoalMenuInjector;

.field public static final LABEL:Ljava/lang/String;


# direct methods
.method static constructor <clinit>()V
    .locals 2

    new-instance v0, Lio/github/jackwener/dsh/feature/conversation/GoalMenuInjector;

    invoke-direct {v0}, Lio/github/jackwener/dsh/feature/conversation/GoalMenuInjector;-><init>()V

    sput-object v0, Lio/github/jackwener/dsh/feature/conversation/GoalMenuInjector;->INSTANCE:Lio/github/jackwener/dsh/feature/conversation/GoalMenuInjector;

    const-string v0, "\u76ee\u6807"

    sput-object v0, Lio/github/jackwener/dsh/feature/conversation/GoalMenuInjector;->LABEL:Ljava/lang/String;

    const-string v0, "\u8bbe\u7f6e\u6216\u67e5\u770b\u672c\u6b21\u4f1a\u8bdd\u7684\u957f\u671f\u76ee\u6807"

    sput-object v0, Lio/github/jackwener/dsh/feature/conversation/GoalMenuInjector;->DESC:Ljava/lang/String;

    # App 自带 dsw_goal_outline（R.drawable id）
    const v0, 0x7f07009c

    invoke-static {v0}, Ljava/lang/Integer;->valueOf(I)Ljava/lang/Integer;

    move-result-object v0

    sput-object v0, Lio/github/jackwener/dsh/feature/conversation/GoalMenuInjector;->ICON:Ljava/lang/Integer;

    return-void
.end method

.method private constructor <init>()V
    .locals 0

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method
