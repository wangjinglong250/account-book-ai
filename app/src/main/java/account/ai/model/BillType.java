package account.ai.model;

/**
 * 收支方向，按枚举名写入 VARCHAR，与表 CHECK 约束一致。
 * 账单分类与账单流水共用。
 */
public enum BillType {
    /** 支出 */
    EXPENSE,
    /** 收入 */
    INCOME
}
