package light.house.basic.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonRawValue;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("user")
public class User {

    @TableId(type = IdType.AUTO)
    private Long id;

    @TableField("cloud_id")
    @JsonProperty("_id")
    private String cloudId;

    private String openid;
    private Integer role;
    private Integer manager;

    @JsonProperty("userInfo")
    @JsonRawValue
    private String userInfo;

    @JsonProperty("followCats")
    @JsonRawValue
    private String followCats;
    private LocalDateTime mdate;
}
