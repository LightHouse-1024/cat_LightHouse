package light.house.basic.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("rating")
public class Rating {

    @TableId(type = IdType.AUTO)
    private Long id;

    @TableField("cloud_id")
    @JsonProperty("_id")
    private String cloudId;

    private String catId;

    @TableField("_openid")
    @JsonProperty("_openid")
    private String openid;

    private Double r1;
    private Double r2;
    private Double r3;
    private Double r4;
    private Double r5;
    private LocalDateTime createDate;
    private LocalDateTime mdate;
}
