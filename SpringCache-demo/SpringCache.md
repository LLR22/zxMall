# SpringCache

​	Spring Cache利用了AOP，实现了基于注解的缓存功能，并且进行了合理的抽象。

​	在项目中，我们对一些改动不频繁但需要经常被访问的数据使用了springcache进行存储。比如首页商品分类和商品目录等。

```java
@Cacheable(cacheNames = "indexVo", key = "'indexVo'")
    @Override
    public IndexVo findIndexData() {
        System.out.println("go DB");
        // 1. 查询所有一级分类（parentId为0的分类）
        List<Category> categoryList = categoryService.lambdaQuery()
                .eq(Category::getParentId, 0) // 过滤出parentId为0的分类，表示一级分类
                .list(); // 执行查询，返回符合条件的分类列表

        // 2. 查询销量最高的前20个商品库存单位（ProductSku）
        List<ProductSku> productSkuList = productSkuService.lambdaQuery()
                .orderByDesc(ProductSku::getSaleNum) // 按照销售数量降序排序
                .last("limit 20") // 限制查询结果为前20条记录
                .list(); // 执行查询，返回销量最高的前20个商品库存单位列表

        // 3. 创建IndexVo对象，用于封装分类列表和商品库存单位列表
        IndexVo indexVo = new IndexVo();
        indexVo.setCategoryList(categoryList); // 设置一级分类列表
        indexVo.setProductSkuList(productSkuList); // 设置热销商品库存单位列表

        // 4. 返回封装好的IndexVo对象
        return indexVo;
    }
```

```java
@Cacheable(cacheNames = "categoryTree", key = "'categoryTree'")
    @Override
    public List<Category> findCategoryTree() {
	    /*
	    查询分类树
	     */
        List<Category> categoryListFromDB = getCategoryListFromDB();
        System.out.println("go DB");
        return categoryListFromDB;
    }
```

​	**效果**

​	以分类目录为例，如果需要通过数据库访问，则输出 go DB，在第二次加载分类目录时：

<img src="SpringCache.assets/image-20250109111547559.png" alt="image-20250109111547559" style="zoom:50%;" />

​	数据并没有从数据库获取，而是从缓存中获取。

<img src="SpringCache.assets/image-20250109111639749.png" alt="image-20250109111639749" style="zoom: 67%;" />