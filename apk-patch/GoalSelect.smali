# 点击「目标」：把输入框草稿设成 "/goal "（setter 会把光标放到末尾）。
# 只调用确认存在的 ComposerState.setText(String)V —— 之前误用了 getFocusRequest，
# 那个属性在字节码里没有对应方法，导致类加载即崩。
.class public final Lio/github/jackwener/dsh/feature/conversation/GoalSelect;
.super Ljava/lang/Object;
.source "GoalSelect.java"

# interfaces
.implements Lkotlin/jvm/functions/Function0;


# instance fields
.field private final state:Lio/github/jackwener/dsh/feature/conversation/ComposerState;


# direct methods
.method public constructor <init>(Lio/github/jackwener/dsh/feature/conversation/ComposerState;)V
    .locals 0

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Lio/github/jackwener/dsh/feature/conversation/GoalSelect;->state:Lio/github/jackwener/dsh/feature/conversation/ComposerState;

    return-void
.end method


# virtual methods
.method public final invoke()Ljava/lang/Object;
    .locals 2

    iget-object v0, p0, Lio/github/jackwener/dsh/feature/conversation/GoalSelect;->state:Lio/github/jackwener/dsh/feature/conversation/ComposerState;

    const-string v1, "/goal "

    invoke-virtual {v0, v1}, Lio/github/jackwener/dsh/feature/conversation/ComposerState;->setText(Ljava/lang/String;)V

    sget-object v0, Lkotlin/Unit;->INSTANCE:Lkotlin/Unit;

    return-object v0
.end method
