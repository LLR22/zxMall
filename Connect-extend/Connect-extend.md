# Connect-extend

​	为了实现互联网任意一个节点访问到本地服务，我们采用的方式是内网穿透。

​	首先为本地8088端口和10086端口建立隧道：

![image-20250109113330151](Connect-extend.assets/image-20250109113330151.png)

隧道建立后可以远程访问到本地的8088和10086.

接着，更改前端的base路径：

<img src="Connect-extend.assets/image-20250109113453011.png" alt="image-20250109113453011" style="zoom: 33%;" />

为了解决跨域问题，修改 zx-gateway中的配置：

```yaml
    gateway:
      globalcors: # 全局跨域配置
        cors-configurations:
          '[/**]': # 匹配所有请求
            allowCredentials: true
            allowedHeaders: '*'
            allowedMethods: '*'
            allowedOrigins: 'https://449c457f.r20.vip.cpolar.cn'
            maxAge: 3600
```

完成上述操作后，互联网中任意一节点可访问到本地的服务：

<img src="Connect-extend.assets/image-20250109113728673.png" alt="image-20250109113728673" style="zoom:33%;" />