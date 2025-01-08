# Minio集群搭建

**Ref：** https://blog.csdn.net/zhiboqingyun/article/details/122915081

# 集群搭建

## 创建四个虚拟机作为集群节点

![image.png](https://cdn.nlark.com/yuque/0/2024/png/40548026/1735570090886-707497bc-a25d-4b86-9922-b3b6026d77c3.png?x-oss-process=image%2Fformat%2Cwebp)

| 节点IP          | 节点名称 |
| --------------- | -------- |
| 192.168.127.133 | minio1   |
| 192.168.127.134 | minio2   |
| 192.168.127.135 | minio3   |
| 192.168.127.136 | minio4   |

## 环境准备

### 挂载磁盘

```
df -h

sudo mount /dev/sdb /data/minio_data/

lsblk
```

### 关闭防火墙

![image-20250106185618858](Minio集群搭建.assets/image-20250106185618858.png)

### 修改主机名称

```
 hostnamectl set-hostname minio
```

![image-20250106185918965](Minio集群搭建.assets/image-20250106185918965.png)

![image-20250106190426976](Minio集群搭建.assets/image-20250106190426976.png)

![image-20250106190203529](Minio集群搭建.assets/image-20250106190203529.png)

![image-20250106190359456](Minio集群搭建.assets/image-20250106190359456.png)

### 修改host文件实现局域网互通

```
sudo nano /etc/hosts
```

​	将下面的内容添加到末尾

```
192.168.127.133 minio1
192.168.127.134 minio2 
192.168.127.135 minio3 
192.168.127.136 minio4
```

​	最后互相间能ping通，说明在这个局域网之中互相连接上了。

![image-20250106191842598](Minio集群搭建.assets/image-20250106191842598.png)

### 修改系统最大文件数

```
ulimit -n #查看最大连接数
ulimit -a
echo "*   soft    nofile  65535" | sudo tee -a /etc/security/limits.conf
echo "*   hard    nofile  65535" | sudo tee -a /etc/security/limits.conf

sysctl -p
reboot
```

![image-20250106192337086](Minio集群搭建.assets/image-20250106192337086.png)

### 创建minio启动脚本和配置文件目录

​	创建minio启动脚本和配置文件目录

```
sudo mkdir -p /data/minio/run && sudo mkdir -p /etc/minio
```

​	下载minio到/data/minio/run目录下

```
(cd /data/minio/run && sudo wget https://dl.min.io/server/minio/release/linux-amd64/minio)
```

### 编写集群启动脚本（所有节点配置文件相同）

​	在/data/minio/run目录下的启动脚本run.sh

```
cd ./data/minio/run
```

```
cd /data/minio/run
sudo nano run.sh
```

```
#!/bin/bash
#export MINIO_ACCESS_KEY=minio
#export MINIO_SECRET_KEY=miniostorage
 
export MINIO_ROOT_USER=minio
export MINIO_ROOT_PASSWORD=miniostorage
 
/data/minio/run/minio server  --config-dir /etc/minio --address ":9000" --console-address ":9001" \
http://192.168.127.133/data/minio_data/data1 http://192.168.127.133/data/minio_data/data2 \
http://192.168.127.134/data/minio_data/data1 http://192.168.127.124/data/minio_data/data2 \
http://192.168.127.135/data/minio_data/data1 http://192.168.127.135/data/minio_data/data2 \
http://192.168.127.136/data/minio_data/data1 http://192.168.127.136/data/minio_data/data2
```

​	systemd配置文件minio.service

```
sudo nano /usr/lib/systemd/system/minio.service
```

```
[Unit]
Description=Minio service
Documentation=https://docs.minio.io/

[Service]
WorkingDirectory=/data/minio/run/
ExecStart=/data/minio/run/run.sh

Restart=on-failure
RestartSec=5

[Install]
WantedBy=multi-user.target
```

### 集群启动

​	修改权限

```
sudo chmod +x /usr/lib/systemd/system/minio.service && sudo chmod +x /data/minio/run/minio && sudo chmod +x /data/minio/run/run.sh
```

​	在/data/minio/run下依次启动每个服务器的minio

```
systemctl daemon-reload
systemctl enable minio && systemctl start minio
systemctl status minio
```

## 效果

![image-20250108001121443](Minio集群搭建.assets/image-20250108001121443.png)

![image-20250108001251683](Minio集群搭建.assets/image-20250108001251683.png)

![image-20250108001344734](Minio集群搭建.assets/image-20250108001344734.png)

## 后续使用

​	首先挂载磁盘

```
sudo mount /dev/sdb /data/minio_data/
```

​	随后启动集群

```
systemctl daemon-reload
systemctl enable minio && systemctl start minio
systemctl status minio
```

