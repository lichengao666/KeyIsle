package com.example.keyisle_android
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.*
import org.junit.Assert.*

class FlowTest {
    @get:Rule val ui=createAndroidComposeRule<MainActivity>()
    @Test fun createSaveAndUnlock(){
        Assume.assumeTrue(ui.activity.packageName.endsWith(".qa") && ui.activity.people.isEmpty())
        fun type(i:Int,s:String){ui.onAllNodes(hasSetTextAction())[i].performScrollTo().performTextInput(s)}
        fun click(s:String){ui.onNodeWithText(s).performScrollTo().performClick()}
        fun waitFor(s:String){ui.waitUntil(30000){ui.onAllNodesWithText(s).fetchSemanticsNodes().isNotEmpty()}}
        val p="demo-test-321"
        click("＋ 添加用户");type(0,"QA user");type(1,p);type(2,p);click("创建保险库")
        waitFor("保险库")
        ui.onNodeWithText("＋").performClick()
        val heading=ui.onNodeWithText("编辑账号").fetchSemanticsNode().boundsInRoot
        val root=ui.onRoot().fetchSemanticsNode().boundsInRoot
        assertEquals(root.center.x,heading.center.x,2f)
        assertTrue(ui.onNodeWithText("返回").fetchSemanticsNode().boundsInRoot.right <= heading.left)
        assertTrue(ui.onNodeWithText("锁定").fetchSemanticsNode().boundsInRoot.left >= heading.right)
        type(1,"Sample")
        ui.runOnIdle{
            ui.activity.getSystemService(android.content.ClipboardManager::class.java)
                .setPrimaryClip(android.content.ClipData.newPlainText("test","名称：Other\n账号：tester\n密码：demo!\n安全码：hidden field"))
        }
        click("粘贴")
        ui.onNodeWithText("核对识别结果").assertDoesNotExist()
        val draft=ui.onAllNodes(hasSetTextAction())[0]
        draft.performTextReplacement("tester")
        click("识别")
        waitFor("请将账号、密码分行，或按名称、账号、密码分三行复制")
        draft.assertTextContains("tester")
        draft.performTextReplacement("名称：Other\n账号：tester\n密码：demo!\n安全码：hidden field")
        click("识别")
        ui.onNodeWithText("返回修改").performClick()
        draft.assertTextContains("tester",substring=true)
        click("识别")
        waitFor("核对识别结果")
        ui.onNodeWithText("名称 · 已有内容，跳过").assertExists()
        ui.onNodeWithText("确认填入").performClick()
        ui.onNodeWithText("tester").assertExists()
        ui.onAllNodes(hasSetTextAction())[3].performScrollTo().performTextReplacement(" password ")
        click("保存账号");waitFor("Sample")
        ui.onNodeWithText(" password ").assertDoesNotExist()
        ui.onNodeWithContentDescription("显示密码").performScrollTo().performClick()
        waitFor(" password ")
        ui.onNodeWithContentDescription("隐藏密码").performClick()
        ui.onNodeWithText(" password ").assertDoesNotExist()
        ui.onNodeWithText("Sample").performScrollTo().performTouchInput{longClick(androidx.compose.ui.geometry.Offset(30f,45f))}
        waitFor("删除")
        ui.onNode(isPopup()).assertExists()
        ui.onNodeWithText("取消").assertDoesNotExist()
        ui.onNodeWithText("删除").performClick()
        ui.onNodeWithText("取消").performClick()
        assertEquals(1L,ui.activity.db!!.rows("accounts").single().getLong("uses"))
        click("锁定");waitFor("QA user");click("QA user");waitFor("解锁")
        assertEquals(1L,ui.activity.store.unlock(p).second.rows("accounts").single().getLong("uses"))
        type(0,p)
        ui.onNodeWithText("解锁").performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
        waitFor("Sample")
        assertEquals(1L,ui.activity.db!!.rows("accounts").single().getLong("uses"))
        ui.onNodeWithText("设置").performClick()
        waitFor("安全与隐私")
        click("后台自动锁定")
        click("不自动锁定")
        ui.onNodeWithText("确定").performClick()
        ui.waitUntil(5000){ui.activity.backgroundSeconds == -1}
        click("闲置自动锁定")
        click("自定义")
        ui.onNode(hasSetTextAction()).performScrollTo().performTextReplacement("7")
        ui.onNodeWithText("确定").performClick()
        ui.waitUntil(5000){ui.activity.idleSeconds == 420}
        click("备份与恢复")
        ui.onNodeWithText("导出加密备份").assertExists()
        ui.onNodeWithText("关闭").performClick()
        click("修改主密码")
        ui.onNodeWithText("取消").performClick()
        for((label,mode) in listOf("浅色" to 1,"深色" to 2,"跟随系统" to 0)){
            click(label)
            ui.onNodeWithText(label).assertIsSelected()
            assertEquals(mode,ui.activity.global.getInt("mode",-1))
        }
        ui.onNodeWithContentDescription("青绿").performScrollTo().performClick().assertIsSelected()
        ui.onNodeWithText("保险库").performClick()
        ui.onNodeWithContentDescription("显示密码").performScrollTo().performClick()
        waitFor(" password ")
        ui.activityRule.scenario.moveToState(androidx.lifecycle.Lifecycle.State.CREATED)
        ui.activityRule.scenario.moveToState(androidx.lifecycle.Lifecycle.State.RESUMED)
        ui.onNodeWithText(" password ").assertDoesNotExist()
        click("Sample");waitFor("更新账号")
        ui.onNodeWithText("修改记录（0）").assertExists()
        val record=ui.activity.db!!.rows("accounts").single()
        assertEquals("hidden field",record.rows("fields").single().str("value"))
        assertEquals(" password ",record.str("pass"))
        assertEquals(3L,record.getLong("uses"))
        assertFalse(structure(record).toString().contains("hidden field"))
        click("返回")
        click("批量添加")
        ui.runOnIdle{
            ui.activity.getSystemService(android.content.ClipboardManager::class.java)
                .setPrimaryClip(android.content.ClipData.newPlainText("batch","Sample----tester----duplicate\nOne----user1----ABC!!\nTwo----user2----XYZ!!"))
        }
        click("从剪贴板粘贴")
        click("识别并预览")
        click("添加 2 条账号")
        ui.onNodeWithText("确认添加").performClick()
        waitFor("Two")
        assertEquals(3,ui.activity.db!!.rows("accounts").size)
        assertEquals(" password ",ui.activity.db!!.rows("accounts").first().str("pass"))
        ui.onNodeWithText("＋").performClick()
        type(1,"DemoBank");type(3,"974201");type(4,"SalaryCard")
        click("＋自定义");type(5,"Branch");type(6,"Hangzhou")
        click("保存账号");waitFor("DemoBank")
        assertEquals("",ui.activity.db!!.rows("accounts").last().str("user"))
        ui.onNodeWithText("标签").performClick()
        click("银行  1")
        waitFor("DemoBank")
        ui.onNodeWithText("Sample").assertDoesNotExist()
        click("银行  ×")
        waitFor("Sample")
        val search=ui.onNode(hasSetTextAction())
        search.performScrollTo().performClick().performTextReplacement("salArY zhou")
        waitFor("猜你想搜")
        ui.onNodeWithText("备注、自定义字段").assertExists()
        search.performTextReplacement("9742")
        waitFor("没有匹配的账号")
        ui.onNodeWithText("猜你想搜").assertDoesNotExist()
        search.performTextReplacement("hidden field")
        ui.onNodeWithText("没有匹配的账号").assertExists()
        search.performTextReplacement("bank")
        waitFor("猜你想搜")
        ui.onNodeWithText("清空").performClick()
        fun holdSample(){
            ui.onNodeWithText("Sample").performScrollTo().performTouchInput{longClick(androidx.compose.ui.geometry.Offset(30f,45f))}
        }
        holdSample()
        ui.onNodeWithText("置顶").performClick()
        ui.waitUntil(10000){ui.activity.db!!.rows("accounts").any{it.optBoolean("pinned")}}
        ui.waitForIdle()
        assertTrue(ui.onNodeWithText("Sample").fetchSemanticsNode().boundsInRoot.top <= ui.onNodeWithText("DemoBank").fetchSemanticsNode().boundsInRoot.top)
        holdSample()
        ui.onNodeWithText("编辑账号").performClick()
        ui.onNode(isToggleable()).performScrollTo().assertIsOn().performClick()
        ui.onAllNodes(hasSetTextAction())[1].performScrollTo().performTextReplacement("updatedUser")
        ui.onAllNodes(hasSetTextAction())[2].performScrollTo().performTextReplacement("newSecret")
        click("更新账号")
        waitFor("Sample")
        click("Sample");waitFor("更新账号")
        val change="将账号「tester」修改为「updatedUser」"
        ui.onNodeWithText(change).assertDoesNotExist()
        click("修改记录（2）")
        ui.onNodeWithText(change).assertExists()
        ui.onNodeWithText("将密码••••••••修改为••••••••").assertExists()
        click("修改记录（2）")
        ui.onNodeWithText(change).assertDoesNotExist()
        click("返回")
        assertFalse(ui.activity.db!!.rows("accounts").any{it.optBoolean("pinned")})
        val incoming=fresh()
        incoming.updateRow("accounts",org.json.JSONObject().put("id",uid()).put("name","Added").put("pass","test-value"))
        val backupFile=java.io.File(ui.activity.cacheDir,"test.kis")
        backupFile.writeBytes("KIB1".toByteArray()+Crypto.wrap(p,incoming.toString().toByteArray()))
        ui.runOnIdle{ui.activity.exporting=false;ui.activity.pending=android.net.Uri.fromFile(backupFile)}
        waitFor("备份密码")
        ui.onNode(hasSetTextAction() and hasAnyAncestor(isDialog())).performTextInput(p)
        ui.onNodeWithText("验证并对比").performClick()
        waitFor("选择恢复方式")
        ui.onNodeWithText("覆盖恢复").performClick()
        ui.onNodeWithText("下一步").performClick()
        ui.onNodeWithText("确认覆盖").assertExists()
        ui.onNodeWithText("返回").performClick()
        ui.onNodeWithText("合并恢复").performClick()
        ui.onNodeWithText("下一步").performClick()
        ui.onNodeWithText("确认合并").performClick()
        waitFor("QA user");click("QA user");waitFor("解锁")
        assertEquals(5,ui.activity.store.unlock(p).second.rows("accounts").size)
        type(0,p)
        ui.onNodeWithText("解锁").performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
        waitFor("Added")
        try {
            ui.runOnIdle{ui.activity.setTimeout(false,1)}
            waitFor("QA user");click("QA user");waitFor("解锁")
        } finally {
            ui.runOnIdle{
                ui.activity.setTimeout(false,60)
                ui.activity.setTimeout(true,0)
            }
        }
    }
}
