package com.qunar.marketing.resource.platform.common.support;

import java.lang.annotation.*;

/**

 判断用户是否需要登入注解
 默认是强登入
 使用方式 强登 @LogIn UserDetail  非强登  @LogIn(required=false) UserDetail
 * @author yunhe.wei
 */
@Target(ElementType.PARAMETER)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface LogIn {
	/**
	 * 默认是强登
	 */
	boolean required() default true;
}
