package com.darkmi.springboot.springshell.domain;

/** 用户：用户名与角色，用户名作为唯一键 */
public record User(String name, String role) {
}
