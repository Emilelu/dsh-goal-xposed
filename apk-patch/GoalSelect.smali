# 点击「目标」时的回调：把输入框草稿置成 "/goal "，并请求聚焦键盘。
# 放在 classes4.dex：classes3 的字符串池已满（66021 > 65535），不能再加字面量。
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
    .locals 3

    iget-object v0, p0, Lio/github/jackwener/dsh/feature/conversation/GoalSelect;->state:Lio/github/jackwener/dsh/feature/conversation/ComposerState;

    const-string v1, "/goal "

    invoke-virtual {v0, v1}, Lio/github/jackwener/dsh/feature/conversation/ComposerState;->setText(Ljava/lang/String;)V

    iget-object v0, p0, Lio/github/jackwener/dsh/feature/conversation/GoalSelect;->state:Lio/github/jackwener/dsh/feature/conversation/ComposerState;

    invoke-virtual {v0}, Lio/github/jackwener/dsh/feature/conversation/ComposerState;->getFocusRequest()I

    move-result v1

    add-int/lit8 v1, v1, 0x1

    invoke-virtual {v0, v1}, Lio/github/jackwener/dsh/feature/conversation/ComposerState;->setFocusRequest(I)V

    sget-object v0, Lkotlin/Unit;->INSTANCE:Lkotlin/Unit;

    return-object v0
.end method
