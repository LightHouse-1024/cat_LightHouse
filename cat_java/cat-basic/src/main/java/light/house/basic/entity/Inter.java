package light.house.basic.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("inter")
public class Inter {

    @TableId(type = IdType.AUTO)
    private Long id;

    @TableField("cloud_id")
    @JsonProperty("_id")
    private String cloudId;

    private Integer type;
    private String uid;
    private String itemId;

    @TableField("_openid")
    @JsonProperty("_openid")
    private String openid;

    private Integer count;
    private LocalDateTime createDate;
    private LocalDateTime mdate;
}
