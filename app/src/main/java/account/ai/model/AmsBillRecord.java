package account.ai.model;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;

/**
 * 账单流水，对应表 ams_bill_record。
 * 金额为正数，收支方向由 type 表示；category_id 只允许叶子分类。
 * 主键为 MyBatis-Plus 雪花 ID，由应用生成；created_at / updated_at 由数据库默认值维护。
 */
@Getter
@Setter
@NoArgsConstructor
@TableName("ams_bill_record")
public class AmsBillRecord implements Serializable {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /** 所属用户 ID */
    private Long userId;

    /** 分类 ID，只允许叶子分类 */
    private Long categoryId;

    /** 收支方向，冗余自分类，避免统计时关联 */
    private BillType type;

    /** 金额（元），正数，数据库 CHECK 限制 amount > 0 */
    private BigDecimal amount;

    /** 业务发生日期，报表按此统计 */
    private LocalDate billDate;

    /** 备注，如"午餐 28 元" */
    private String remark;

    /** 来源，默认手动记账 */
    private RecordSource source = RecordSource.MANUAL;

    /** AI 记账时关联的聊天消息 ID，便于回溯 */
    private Long chatMessageId;

    /** 软删标记，查询默认过滤 */
    private Boolean isDeleted = false;

    private OffsetDateTime createdAt;

    private OffsetDateTime updatedAt;

    /** 账单来源，按枚举名写入 VARCHAR，与表 CHECK 约束一致 */
    public enum RecordSource {
        /** 手动记账 */
        MANUAL,
        /** AI 助手记账 */
        AI,
        /** 外部导入 */
        IMPORT
    }
}
