package account.ai.model;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.io.Serializable;
import java.time.OffsetDateTime;

/**
 * 账单分类，对应表 ams_bill_category。
 * 系统预置分类 user_id 为 0，用户自定义分类为对应用户 ID；最多三级，仅叶子分类可记账。
 * 主键为 MyBatis-Plus 雪花 ID，由应用生成；created_at / updated_at 由数据库默认值维护。
 */
@Getter
@Setter
@NoArgsConstructor
@TableName("ams_bill_category")
public class AmsBillCategory implements Serializable {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /** 所属用户 ID，0 表示系统预置分类 */
    private Long userId = 0L;

    /** 父分类 ID，0 表示一级分类 */
    private Long parentId = 0L;

    /** 层级：1-一级，2-二级，3-三级，数据库 CHECK 限制在 1~3 */
    private Integer level = 1;

    /** 收支方向 */
    private BillType type;

    /** 分类名称，同一用户同一父级下唯一 */
    private String name;

    /** 图标标识，供前端展示 */
    private String icon;

    /** 同级排序，越小越靠前 */
    private Integer sortOrder = 0;

    /** 是否启用，停用后不可再记账但保留历史 */
    private Boolean isEnabled = true;

    private OffsetDateTime createdAt;

    private OffsetDateTime updatedAt;
}
