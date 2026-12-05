package cn.hkim.addon.compat

//? if 26.3 {
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext
//? } else {
//import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderPassRenderContext
//? }

//? if 26.3 {
typealias LevelRenderContextCompat = LevelRenderContext
//? } else {
//typealias LevelRenderContextCompat = LevelRenderPassRenderContext
//? }
