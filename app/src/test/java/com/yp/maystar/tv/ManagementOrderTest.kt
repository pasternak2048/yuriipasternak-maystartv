package com.yp.maystar.tv
import org.junit.Assert.assertEquals
import org.junit.Test
class ManagementOrderTest {
 @Test fun movesOnlyVisibleEntries() {
  assertEquals(listOf("b","hidden","a"), moveInVisibleOrder(listOf("a","hidden","b"),"a",1,setOf("a","b")))
 }
}
