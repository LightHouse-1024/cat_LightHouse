package light.house.basic.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("comment")
public class Comment {

    @TableId(type = IdType.AUTO)
    private Long id;

    @TableField("cloud_id")
    @JsonProperty("_id")
    private String cloudId;

    private String catId;
    private String userOpenid;

    @TableField("_openid")
    @JsonProperty("_openid")
    private String openid;

    private String content;
    private String paperColor;
    private Integer needVerify;

    @TableLogic
    private Integer deleted;

    private LocalDateTime createDate;
    private LocalDateTime mdate;
}
