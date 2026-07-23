package light.house.basic.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("badge_def")
public class BadgeDef {

    @TableId(type = IdType.AUTO)
    private Long id;

    @TableField("cloud_id")
    @JsonProperty("_id")
    private String cloudId;

    private String name;
    private String img;
    @TableField("`desc`")
    private String desc;
    private String level;
    private String rankDesc;

    @TableField("_openid")
    @JsonProperty("_openid")
    private String openid;

    private LocalDateTime createDate;
    private LocalDateTime mdate;
}
