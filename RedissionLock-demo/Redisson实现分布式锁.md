# Redisson实现分布式锁

**任务：**利用分布式锁保证商品不会超卖。

**Ref：**[使用 Redisson 框架基于 Redis 实现分布式锁 - 乔京飞 - 博客园](https://www.cnblogs.com/studyjobs/p/18187085)

## 分布式锁方案

| **方案**                    | **原理**                                                     | **实现方式**                                                 | **优点**                                             | **缺点**                                                     | **适用场景**                           |
| --------------------------- | ------------------------------------------------------------ | ------------------------------------------------------------ | ---------------------------------------------------- | ------------------------------------------------------------ | -------------------------------------- |
| **基于数据库的分布式锁**    | 利用数据库原子操作（如 `SELECT FOR UPDATE` 或唯一索引）实现锁。 | 使用数据库的行锁或唯一索引锁来保证资源的独占访问。           | 简单易实现，适合低并发场景。                         | 性能低，数据库可能成为瓶颈；锁粒度粗。                       | 低并发，简单的分布式场景。             |
| **基于Redis的分布式锁**     | 利用Redis的原子命令（如 `SETNX`、`EXPIRE`）来实现锁。        | 使用 `SETNX` 或 `SET` 命令获取锁，设置过期时间来避免死锁；Redisson 提供高级封装，支持重入锁等。 | 高性能，适合高并发场景；实现简单，易扩展。           | 需要管理 Redis 集群；锁的过期时间设置不当可能导致死锁。      | 高并发场景，快速锁定和释放。           |
| **基于ZooKeeper的分布式锁** | 通过ZooKeeper的节点创建和监听机制实现分布式锁。              | 创建临时顺序节点，客户端通过获取最小顺序节点来获取锁，节点失效后自动删除，其他客户端可重新获取。 | 强一致性，保证锁的公平性；适合需要严格一致性的应用。 | 性能较低，尤其在高并发时；ZooKeeper 运维复杂。               | 强一致性要求高的场景，协调多个系统。   |
| **基于Etcd的分布式锁**      | 利用Etcd的强一致性分布式键值存储实现分布式锁。               | 使用 `CAS` 操作（Compare-and-Swap）来原子性地创建和删除锁。  | 强一致性，可靠性高。                                 | 性能较低，尤其是在集群规模较大时；可能成为瓶颈。             | 强一致性要求的分布式应用。             |
| **基于Consul的分布式锁**    | 通过Consul的键值存储实现分布式锁。                           | 使用 `KV` 存储来存放锁的标识，通过 `CAS` 操作进行原子性设置和释放。 | 支持强一致性；易于集成到服务发现和配置管理中。       | 性能较低，可能成为瓶颈。                                     | 适用于配置管理、服务发现相关的锁场景。 |
| **基于消息队列的分布式锁**  | 利用消息队列的顺序消费机制实现锁。                           | 将锁请求转化为消息，消费者按顺序获取锁，保证只有一个消费者能获得锁。 | 实现简单，适用于任务调度场景。                       | 性能较低，尤其在高并发情况下，可能成为性能瓶颈。             | 任务调度和需要顺序执行的场景。         |
| **基于文件的分布式锁**      | 通过共享文件系统来控制锁。                                   | 在共享文件系统中创建特定的锁文件，文件存在时表示锁被占用，文件删除时表示锁释放。 | 实现简单，适合小规模应用。                           | 性能差，适用高并发场景不佳；锁的竞争较高时，容易影响系统性能。 | 小规模应用，低并发场景。               |
| **基于内存的分布式锁**      | 通过内存缓存（如 Memcached、Redis）存储锁信息。              | 在内存中设置唯一标识的锁，通过原子操作（如 `SETNX`）来管理锁的获取和释放。 | 性能高，低延迟；适用于快速锁定和释放。               | 锁容易丢失，适用高并发环境时可能失效。                       | 高并发、低延迟场景，要求快速锁定资源。 |
| **基于自旋锁的分布式锁**    | 通过不断尝试获取锁来实现。                                   | 进程不断尝试获取锁，直到获取成功。                           | 适用于短期锁，避免锁竞争。                           | 锁竞争激烈时会导致性能问题，资源浪费。                       | 短时间内获取锁的场景，适合低延迟需求。 |

## 环境配置

​	导入依赖

```yaml
<dependencies>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-web</artifactId>
        </dependency>
        <!--引入 redis 的 starter 依赖包-->
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-data-redis</artifactId>
        </dependency>
        <!--引入 redisson 的 starter 依赖包-->
        <dependency>
            <groupId>org.redisson</groupId>
            <artifactId>redisson-spring-boot-starter</artifactId>
            <version>3.30.0</version>
        </dependency>
        <dependency>
            <groupId>org.projectlombok</groupId>
            <artifactId>lombok</artifactId>
        </dependency>
    </dependencies>
    <build>
        <plugins>
            <plugin>
                <groupId>org.springframework.boot</groupId>
                <artifactId>spring-boot-maven-plugin</artifactId>
                <version>2.4.5</version>
            </plugin>
        </plugins>
    </build>
```

## Redisson实现加锁解锁

<img src="Redisson实现分布式锁.assets/image-20250107094134286.png" alt="image-20250107094134286" style="zoom:50%;" />

```java
@Autowired
    private RedissonClient redissonClient;

//--------------获取分布式锁-----------------//
 RLock lock = redissonClient.getLock("mylock");

//---------------尝试加锁-------------------//
// 1. 如果获取锁失败，则阻塞等待
// 2. 如果获取锁成功，锁的有效期是3秒，超时后自动解锁
 lock.lock(3, TimeUnit.SECONDS);

//-------------解锁----------------//
// Redisson有watchdog机制，锁有默认有效时间，watchdog会自动续费有效时间。当机器死机时
// watchdog也挂掉，不会自动续费，锁超时后自动解除，避免死锁问题
 lock.unlock();
```

​	**分布式锁实现商品库存管理**

<img src="Redisson实现分布式锁.assets/image-20250107094247411.png" alt="image-20250107094247411" style="zoom:50%;" />

​	修改 product-service的 deductInventories 和 deductInventory：

```java
// deductInventories 
//--------------extend：Redisson加锁------------------//
        // 只有拿到锁才能去更新数据库信息，防止商品库存超发
        // ex1. 获取分布式锁
        RLock lock = redissonClient.getLock("mylock");
        // ex2. 申请锁
        lock.lock(3, TimeUnit.SECONDS);
        // ex3. 获取锁成功，执行后续工作
        try{
            // 执行批量更新
            if (!updateList.isEmpty()) {
                Boolean result = updateBatchById(updateList);
                log.error("hihihihihi");
                return result;
            }
        } catch (Exception e){
            String exceotion_message = e.getMessage();
            System.out.println(exceotion_message);
        } finally {
            // ex4. 解锁
            lock.unlock();
        }
        //----------------end--------------------//

```

```java
// deductInventory
//----------Redisson加锁------------//
        RLock lock = redissonClient.getLock("mylock");
        lock.lock(3, TimeUnit.SECONDS);
        try{
            // 扣减库存
            LambdaUpdateWrapper<ProductSku> set = Wrappers.lambdaUpdate(ProductSku.class)
                    .eq(ProductSku::getId, skuId)
                    .set(ProductSku::getStockNum, currentInventory- num);
            update(set);
        } catch (Exception e){
            String exceotion_message = e.getMessage();
            System.out.println(exceotion_message);
        } finally {
            lock.unlock();
        }
//------------end---------------//
```

## 测试

​	使用 jmeter 在deductInventory上进行测试：

```
localhost:9001/productSku/deductInventory/10/6
```

### 未实现锁功能

| 商品id | 库存剩余数量 |
| ------ | ------------ |
| 10     | 100          |

​	jemeter设置：3个线程同时启动，理论上应该扣除90。

![image-20250107105454244](Redisson实现分布式锁.assets/image-20250107105454244.png)

​	未加锁时，三个线程同时查询到100，最后设置减去30，得到70.此时出现错误，因为实际上应该剩余10，但是没有锁的限制，出现异常情况。

​	<img src="Redisson实现分布式锁.assets/image-20250107105550119.png" alt="image-20250107105550119" style="zoom:50%;" />

### 实现锁的功能

​	在同样的配置下，加锁后，进行第二次实验。

​	3个线程依次执行，最后剩余10，符合正常结果。

<img src="Redisson实现分布式锁.assets/image-20250107105341109.png" alt="image-20250107105341109" style="zoom:50%;" />