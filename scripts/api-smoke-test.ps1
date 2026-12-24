# ============================================================
# 云枢项目管理平台 - 接口冒烟/功能测试脚本
# 用法: pwsh -File scripts\api-smoke-test.ps1
# 前提: 后端已启动在 http://localhost:18080/api（管理员 admin/admin123）
# 说明: 脚本会创建名称带 [SMOKE-时间戳] 的临时数据，并在结尾尽量清理
# ============================================================
param([string]$BaseUrl = 'http://localhost:18080/api')

$ErrorActionPreference = 'Stop'
$script:token = $null
$script:pass = 0
$script:fail = 0
$script:results = [System.Collections.Generic.List[object]]::new()
$script:info = [System.Collections.Generic.List[string]]::new()
$stamp = Get-Date -Format 'HHmmss'
$today = (Get-Date).Date

function Reset-Counters { }

function Pass([string]$name, [string]$detail = '') {
    $script:pass++
    $script:results.Add([pscustomobject]@{ Result = 'PASS'; Case = $name; Detail = $detail })
    Write-Host ("[PASS] {0} {1}" -f $name, $detail) -ForegroundColor Green
}
function Fail([string]$name, [string]$detail = '') {
    $script:fail++
    $script:results.Add([pscustomobject]@{ Result = 'FAIL'; Case = $name; Detail = $detail })
    Write-Host ("[FAIL] {0} {1}" -f $name, $detail) -ForegroundColor Red
}

function Call-Api {
    param([string]$Method, [string]$Path, $Body = $null)
    $reqArgs = @{ Uri = "$BaseUrl$Path"; Method = $Method; TimeoutSec = 60 }
    if ($script:token) { $reqArgs.Headers = @{ Authorization = "Bearer $($script:token)" } }
    if ($null -ne $Body) {
        $reqArgs.ContentType = 'application/json; charset=utf-8'
        $reqArgs.Body = ($Body | ConvertTo-Json -Depth 10 -Compress)
    }
    try {
        return Invoke-RestMethod @reqArgs
    } catch {
        $detail = $_.Exception.Message
        if ($_.ErrorDetails -and $_.ErrorDetails.Message) { $detail = $_.ErrorDetails.Message }
        return [pscustomobject]@{ code = -1; msg = $detail; data = $null; httpError = $true }
    }
}

# 调用并断言 code=200，返回 data；失败记录 FAIL 并返回 $null
function Step {
    param([string]$Name, [string]$Method, [string]$Path, $Body = $null, [switch]$AllowNull)
    $res = Call-Api -Method $Method -Path $Path -Body $Body
    if ($res.code -eq 200) {
        if (-not $AllowNull -and $null -eq $res.data) { Fail $Name "code=200 但 data 为空"; return $null }
        Pass $Name
        return $res.data
    } else {
        Fail $Name ("code={0} msg={1}" -f $res.code, $res.msg)
        return $null
    }
}

function Expect-Fail {
    param([string]$Name, [string]$Method, [string]$Path, $Body = $null)
    $res = Call-Api -Method $Method -Path $Path -Body $Body
    if ($res.code -ne 200) { Pass $Name ("code={0} msg={1}" -f $res.code, $res.msg) }
    else { Fail $Name "预期失败但返回成功" }
}

function Test-Download {
    param([string]$Name, [string]$Path)
    try {
        $h = @{ Authorization = "Bearer $($script:token)" }
        $r = Invoke-WebRequest -Uri "$BaseUrl$Path" -Headers $h -TimeoutSec 60 -UseBasicParsing
        if ($r.StatusCode -eq 200 -and $r.RawContentLength -gt 0) { Pass $Name ("bytes={0}" -f $r.RawContentLength) }
        else { Fail $Name "status=$($r.StatusCode) length=$($r.RawContentLength)" }
    } catch { Fail $Name $_.Exception.Message }
}

function Test-Upload {
    param([string]$Name, [string]$Path, [string]$FilePath, [string]$Note)
    try {
        $form = @{ file = Get-Item -LiteralPath $FilePath; note = $Note }
        $r = Invoke-RestMethod -Uri "$BaseUrl$Path" -Method Post -Headers @{ Authorization = "Bearer $($script:token)" } -Form $form -TimeoutSec 60
        if ($r.code -eq 200) { Pass $Name; return $r.data } else { Fail $Name ("code={0} msg={1}" -f $r.code, $r.msg); return $null }
    } catch {
        $d = $_.Exception.Message; if ($_.ErrorDetails -and $_.ErrorDetails.Message) { $d = $_.ErrorDetails.Message }
        Fail $Name $d; return $null
    }
}

function Query($path) {
    $sep = if ($path.Contains('?')) { '&' } else { '?' }
    return Call-Api -Method 'GET' -Path $path
}

# 简单取列表：兼容 PageResult{records/list} 或数组
function Get-Records($pageObj) {
    if ($null -eq $pageObj) { return @() }
    if ($pageObj -is [array]) { return $pageObj }
    if ($pageObj.PSObject.Properties.Name -contains 'rows') { return @($pageObj.rows) }
    if ($pageObj.PSObject.Properties.Name -contains 'records') { return @($pageObj.records) }
    if ($pageObj.PSObject.Properties.Name -contains 'list') { return @($pageObj.list) }
    return @()
}

$tmpFile = Join-Path $env:TEMP "smoke_$stamp.txt"
Set-Content -LiteralPath $tmpFile -Value "云枢平台冒烟测试文档内容 $stamp" -Encoding UTF8

# 清理用 ID
$ids = @{ dept = $null; menu = $null; role = $null; teamA = $null; teamB = $null; project = $null; task1 = $null; task2 = $null; iter = $null; iter2 = $null; feedback = $null; doc = $null; weekly = $null; minutes = $null; category = $null; article = $null; room = $null; reservation = $null; dep = $null; cross = $null; comment = $null; userId = $null }
$deptName = "[SMOKE-$stamp]测试部门"
$menuName = "[SMOKE-$stamp]测试菜单"
$roleName = "[SMOKE-$stamp]测试角色"
$roleKey = "smoke_role_$stamp"
$teamAName = "[SMOKE-$stamp]团队A"
$teamBName = "[SMOKE-$stamp]团队B"
$projectName = "[SMOKE-$stamp]测试项目"
$projectCode = "SMOKE_$stamp"
$roomName = "[SMOKE-$stamp]测试会议室"

try {
    # ==================== 0. 认证 ====================
    Write-Host "`n===== 一、认证与权限 =====" -ForegroundColor Cyan
    $loginRes = Call-Api -Method 'Post' -Path '/auth/login' -Body @{ username = 'admin'; password = 'admin123' }
    if ($loginRes.code -eq 200 -and $loginRes.data.accessToken) {
        $script:token = $loginRes.data.accessToken
        $refreshToken = $loginRes.data.refreshToken
        Pass '登录 admin/admin123' ("roleCount={0}" -f @($loginRes.data.user.roles).Count)
    } else {
        Fail '登录 admin/admin123' ("code={0} msg={1}" -f $loginRes.code, $loginRes.msg)
        throw "登录失败，后续测试终止"
    }

    # 未登录访问应被拒绝
    $savedToken = $script:token; $script:token = $null
    $unauth = Call-Api -Method 'Get' -Path '/auth/info'
    $script:token = $savedToken
    if ($unauth.code -ne 200) { Pass '未登录访问 /auth/info 被拒绝' ("code={0}" -f $unauth.code) } else { Fail '未登录访问 /auth/info 被拒绝' '返回了成功' }

    # 错误密码
    $badLogin = Call-Api -Method 'Post' -Path '/auth/login' -Body @{ username = 'admin'; password = 'wrong-password-xyz' }
    if ($badLogin.code -ne 200) { Pass '错误密码登录被拒绝' ("code={0}" -f $badLogin.code) } else { Fail '错误密码登录被拒绝' '返回了成功' }

    $infoRes = Query '/auth/info'
    if ($infoRes.code -eq 200 -and $infoRes.data.username -eq 'admin') {
        $adminId = $infoRes.data.userId
        Pass '获取当前用户信息 /auth/info' ("permCount={0}" -f @($infoRes.data.permissions).Count)
    } else { Fail '获取当前用户信息 /auth/info' ("code={0} msg={1}" -f $infoRes.code, $infoRes.msg); $adminId = 1 }

    $routerRes = Query '/auth/routers'
    $routeCount = @($routerRes.data).Count
    if ($routerRes.code -eq 200 -and $routeCount -gt 0) { Pass '动态路由 /auth/routers' ("topRoutes=$routeCount") } else { Fail '动态路由 /auth/routers' ("code={0} data={1}" -f $routerRes.code, $routerRes.data) }

    if ($refreshToken) {
        $script:token = $null
        $refreshRes = Call-Api -Method 'Post' -Path '/auth/refresh' -Body @{ refreshToken = $refreshToken }
        if ($refreshRes.code -eq 200 -and $refreshRes.data.accessToken) {
            $script:token = $refreshRes.data.accessToken
            $refreshToken = $refreshRes.data.refreshToken
            Pass '刷新令牌 /auth/refresh（旧令牌已失效，使用新令牌继续）'
        } else {
            $script:token = $savedToken
            Fail '刷新令牌 /auth/refresh' ("code={0} msg={1}" -f $refreshRes.code, $refreshRes.msg)
        }
    }

    # ==================== 1. 系统管理 ====================
    Write-Host "`n===== 二、系统管理（用户/部门/菜单/角色/团队） =====" -ForegroundColor Cyan
    $userPage = Query '/system/user/page?pageNum=1&pageSize=10'
    if ($userPage.code -eq 200 -and (Get-Records $userPage.data).Count -ge 1) { Pass '用户分页查询' ("total={0}" -f $userPage.data.total) } else { Fail '用户分页查询' ("code={0} msg={1}" -f $userPage.code, $userPage.msg) }

    $userOpts = Query '/system/user/options'
    if ($userOpts.code -eq 200 -and @($userOpts.data).Count -ge 1) {
        $ids.userId = @($userOpts.data | Where-Object { $_.userId -ne $adminId })[0].userId
        if (-not $ids.userId) { $ids.userId = @($userOpts.data)[0].userId }
        Pass '用户下拉选项' ("userId={0}" -f $ids.userId)
    } else { Fail '用户下拉选项' ("code={0}" -f $userOpts.code); $ids.userId = $adminId }

    # 部门
    $deptTree = Query '/system/dept/tree-all'
    if ($deptTree.code -eq 200 -and @($deptTree.data).Count -ge 1) { Pass '部门树查询' } else { Fail '部门树查询' ("code={0}" -f $deptTree.code) }
    $ids.dept = Step '新增部门' 'Post' '/system/dept' @{ parentId = 0; deptName = $deptName; deptCode = "SMOKE_D_$stamp"; orderNum = 99; status = 0 }
    if ($ids.dept) {
        Step '修改部门' 'Put' "/system/dept/$($ids.dept)" @{ parentId = 0; deptName = "$deptName-改"; deptCode = "SMOKE_D_$stamp"; orderNum = 98; status = 0 } -AllowNull | Out-Null
        $dl = Query '/system/dept/list'
        if ($dl.code -eq 200 -and (@($dl.data | Where-Object { $_.deptId -eq $ids.dept }).Count -gt 0)) { Pass '部门列表包含新增部门' } else { Fail '部门列表包含新增部门' }
        Step '删除部门' 'Delete' "/system/dept/$($ids.dept)" -AllowNull | Out-Null
        $ids.dept = $null
    }

    # 菜单（动态菜单/按钮权限维护）
    $menuTreeRes = Query '/system/menu/tree'
    if ($menuTreeRes.code -eq 200 -and @($menuTreeRes.data).Count -ge 1) { Pass '菜单树查询' ("topMenus={0}" -f @($menuTreeRes.data).Count) } else { Fail '菜单树查询' }
    $ids.menu = Step '新增菜单' 'Post' '/system/menu' @{ parentId = 0; menuName = $menuName; orderNum = 999; path = "/smoke-$stamp"; component = 'smoke/index'; menuType = 'C'; visible = 0; status = 0; perms = "smoke:test:$stamp"; icon = 'AppstoreOutlined' }
    if ($ids.menu) {
        Step '修改菜单' 'Put' "/system/menu/$($ids.menu)" @{ parentId = 0; menuName = "$menuName-改"; orderNum = 998; path = "/smoke-$stamp"; component = 'smoke/index'; menuType = 'C'; visible = 0; status = 0; perms = "smoke:test:$stamp"; icon = 'AppstoreOutlined' } -AllowNull | Out-Null
        $ml = Query '/system/menu/list'
        if ($ml.code -eq 200 -and (@($ml.data | Where-Object { $_.menuId -eq $ids.menu }).Count -gt 0)) { Pass '菜单列表包含新增菜单' } else { Fail '菜单列表包含新增菜单' }
        Step '删除菜单' 'Delete' "/system/menu/$($ids.menu)" -AllowNull | Out-Null
        $ids.menu = $null
    }

    # 角色
    $ids.role = Step '新增角色' 'Post' '/system/role' @{ roleName = $roleName; roleKey = $roleKey; roleSort = 99; dataScope = 1; status = 0; remark = '自动化冒烟测试'; menuIds = @() }
    if ($ids.role) {
        $roleGet = Query "/system/role/$($ids.role)"
        if ($roleGet.code -eq 200 -and $roleGet.data.roleKey -eq $roleKey) { Pass '角色详情查询' } else { Fail '角色详情查询' ("code={0}" -f $roleGet.code) }
        $rp = Query "/system/role/page?pageNum=1&pageSize=10&roleKey=$roleKey"
        if ($rp.code -eq 200 -and (Get-Records $rp.data).Count -ge 1) { Pass '角色分页查询' } else { Fail '角色分页查询' ("code={0}" -f $rp.code) }
        Step '修改角色' 'Put' "/system/role/$($ids.role)" @{ roleName = "$roleName-改"; roleKey = $roleKey; roleSort = 98; dataScope = 1; status = 0; remark = '自动化冒烟测试-改'; menuIds = @() } -AllowNull | Out-Null
        Step '删除角色' 'Delete' "/system/role/$($ids.role)" -AllowNull | Out-Null
        $ids.role = $null
    }
    $roleOpt = Query '/system/role/option-list'
    if ($roleOpt.code -eq 200 -and @($roleOpt.data).Count -ge 1) { Pass '角色下拉选项' ("count={0}" -f @($roleOpt.data).Count) } else { Fail '角色下拉选项' ("code={0}" -f $roleOpt.code) }
    if ($ids.userId) {
        $ur = Query "/system/user/$($ids.userId)/role-ids"
        if ($ur.code -eq 200) { Pass '查询用户已分配角色' } else { Fail '查询用户已分配角色' ("code={0}" -f $ur.code) }
    }

    # 团队
    $ids.teamA = Step '新增团队A' 'Post' '/system/team' @{ name = $teamAName; description = '冒烟测试A'; leaderId = $adminId; networkEnv = '内网'; status = 'ACTIVE' }
    $ids.teamB = Step '新增团队B' 'Post' '/system/team' @{ name = $teamBName; description = '冒烟测试B'; leaderId = $adminId; networkEnv = '外网'; status = 'ACTIVE' }
    if ($ids.teamA) {
        $tp = Query "/system/team/page?pageNum=1&pageSize=10&name=$([uri]::EscapeDataString($teamAName))"
        if ($tp.code -eq 200 -and (Get-Records $tp.data).Count -ge 1) { Pass '团队分页查询' } else { Fail '团队分页查询' ("code={0}" -f $tp.code) }
        $ta = Query '/system/team/all'
        if ($ta.code -eq 200 -and (@($ta.data | Where-Object { $_.id -eq $ids.teamA }).Count -gt 0)) { Pass '团队全量列表' } else { Fail '团队全量列表' ("code={0}" -f $ta.code) }
        Step '修改团队' 'Put' "/system/team/$($ids.teamA)" @{ name = "$teamAName-改"; description = '冒烟测试A改'; leaderId = $adminId; networkEnv = '内网'; status = 'ACTIVE' } -AllowNull | Out-Null
        Step '添加团队成员' 'Post' "/system/team/$($ids.teamA)/members" @{ userIds = @($ids.userId); role = 'MEMBER' } -AllowNull | Out-Null
        $tm = Query "/system/team/$($ids.teamA)/members"
        if ($tm.code -eq 200 -and (@($tm.data | Where-Object { $_.userId -eq $ids.userId }).Count -gt 0)) { Pass '查询团队成员' } else { Fail '查询团队成员' ("code={0}" -f $tm.code) }
        Step '修改团队成员角色' 'Put' "/system/team/$($ids.teamA)/members/$($ids.userId)/role" @{ role = 'ADMIN' } -AllowNull | Out-Null
        Step '移除团队成员' 'Delete' "/system/team/$($ids.teamA)/members/$($ids.userId)" -AllowNull | Out-Null
    }

    # ==================== 2. 项目 / 里程碑 / 模块 ====================
    Write-Host "`n===== 三、项目管理 =====" -ForegroundColor Cyan
    $d1 = $today.ToString('yyyy-MM-dd')
    $dEnd = $today.AddDays(60).ToString('yyyy-MM-dd')
    $ids.project = Step '新增项目' 'Post' '/pm/projects' @{ name = $projectName; code = $projectCode; description = '自动化冒烟测试项目'; startDate = $d1; endDate = $dEnd; status = 'ACTIVE'; managerId = $adminId }
    if (-not $ids.project) { throw '创建项目失败，后续业务测试无法继续' }
    Expect-Fail '项目编码重复应被拒绝' 'Post' '/pm/projects' @{ name = "$projectName-dup"; code = $projectCode; startDate = $d1; endDate = $dEnd; managerId = $adminId }

    $pp = Query "/pm/projects/page?pageNum=1&pageSize=10&code=$projectCode"
    if ($pp.code -eq 200 -and (Get-Records $pp.data).Count -eq 1) { Pass '项目分页查询' } else { Fail '项目分页查询' ("code={0}" -f $pp.code) }
    $pa = Query '/pm/projects/all'
    if ($pa.code -eq 200 -and (@($pa.data | Where-Object { $_.id -eq $ids.project }).Count -gt 0)) { Pass '项目全量列表' } else { Fail '项目全量列表' ("code={0}" -f $pa.code) }
    $pd = Query "/pm/projects/$($ids.project)"
    if ($pd.code -eq 200 -and $pd.data.code -eq $projectCode) { Pass '项目详情查询' } else { Fail '项目详情查询' ("code={0} msg={1}" -f $pd.code, $pd.msg) }
    Step '修改项目' 'Put' "/pm/projects/$($ids.project)" @{ name = "$projectName-改"; code = $projectCode; description = '自动化冒烟测试项目-改'; startDate = $d1; endDate = $dEnd; status = 'ACTIVE'; managerId = $adminId } -AllowNull | Out-Null
    $ps = Query "/pm/projects/$($ids.project)/stats"
    if ($ps.code -eq 200 -and $ps.data.project.id -eq $ids.project) { Pass '项目统计 /stats' } else { Fail '项目统计 /stats' ("code={0}" -f $ps.code) }

    # 项目成员
    Step '添加项目成员' 'Post' "/pm/projects/$($ids.project)/members" @{ userIds = @($ids.userId); role = 'MEMBER' } -AllowNull | Out-Null
    $pmem = Query "/pm/projects/$($ids.project)/members"
    if ($pmem.code -eq 200 -and (@($pmem.data | Where-Object { $_.userId -eq $ids.userId }).Count -gt 0)) { Pass '查询项目成员' } else { Fail '查询项目成员' ("code={0}" -f $pmem.code) }
    Step '修改项目成员角色' 'Put' "/pm/projects/$($ids.project)/members/$($ids.userId)/role" @{ role = 'MANAGER' } -AllowNull | Out-Null
    Step '移除项目成员' 'Delete' "/pm/projects/$($ids.project)/members/$($ids.userId)" -AllowNull | Out-Null

    # 里程碑
    $msId = Step '新增里程碑' 'Post' '/pm/milestones' @{ projectId = $ids.project; name = 'M1 需求评审'; description = '冒烟测试里程碑'; plannedDate = $today.AddDays(15).ToString('yyyy-MM-dd'); status = 'PENDING'; weight = 50; sortOrder = 1 }
    if ($msId) {
        $msList = Query "/pm/milestones?projectId=$($ids.project)"
        if ($msList.code -eq 200 -and (@($msList.data | Where-Object { $_.id -eq $msId }).Count -gt 0)) { Pass '里程碑列表' } else { Fail '里程碑列表' ("code={0}" -f $msList.code) }
        Step '修改里程碑' 'Put' "/pm/milestones/$msId" @{ projectId = $ids.project; name = 'M1 需求评审-改'; description = '冒烟测试里程碑'; plannedDate = $today.AddDays(16).ToString('yyyy-MM-dd'); status = 'PENDING'; weight = 60; sortOrder = 1 } -AllowNull | Out-Null
    }

    # 模块（4 层树）
    $modIds = @()
    $parent = 0
    $modNames = @('一级模块', '二级模块', '三级模块', '四级叶子模块')
    for ($i = 0; $i -lt 4; $i++) {
        $mid = Step ("新增模块-{0}" -f $modNames[$i]) 'Post' '/pm/modules' @{ projectId = $ids.project; parentId = $parent; name = "$($modNames[$i])-$stamp"; phase = 'DEV'; description = '冒烟测试'; sortOrder = $i }
        if (-not $mid) { break }
        $modIds += $mid
        $parent = $mid
    }
    if ($modIds.Count -ge 4) {
        $mt = Query "/pm/modules/tree?projectId=$($ids.project)"
        if ($mt.code -eq 200 -and @($mt.data).Count -ge 1) { Pass '模块树查询' } else { Fail '模块树查询' ("code={0}" -f $mt.code) }
        $ml = Query "/pm/modules/leaves?projectId=$($ids.project)"
        if ($ml.code -eq 200 -and (@($ml.data | Where-Object { $_.id -eq $modIds[3] }).Count -gt 0) -and (@($ml.data | Where-Object { $_.id -eq $modIds[0] }).Count -eq 0)) { Pass '模块叶子节点查询（仅叶子）' } else { Fail '模块叶子节点查询（仅叶子）' ("code={0}" -f $ml.code) }
        Step '修改模块' 'Put' "/pm/modules/$($modIds[3])" @{ projectId = $ids.project; parentId = $modIds[2]; name = "四级叶子模块-改-$stamp"; phase = 'DEV'; description = '冒烟测试-改'; sortOrder = 1 } -AllowNull | Out-Null
        Step '模块移动（同级排序）' 'Post' "/pm/modules/$($modIds[3])/move" @{ newParentId = $modIds[2]; sortOrder = 2 } -AllowNull | Out-Null
        $mprog = Query "/pm/modules/$($modIds[0])/progress"
        if ($mprog.code -eq 200) { Pass '模块进度查询' } else { Fail '模块进度查询' ("code={0}" -f $mprog.code) }
        Step '刷新项目模块统计' 'Post' "/pm/modules/projects/$($ids.project)/refresh-stats" $null -AllowNull | Out-Null
    }

    # ==================== 3. 任务 ====================
    Write-Host "`n===== 四、任务管理 =====" -ForegroundColor Cyan
    $tStart = $today.ToString('yyyy-MM-dd'); $tDue = $today.AddDays(10).ToString('yyyy-MM-dd')
    $ids.task1 = Step '新增任务1' 'Post' '/pm/tasks' @{ projectId = $ids.project; title = '冒烟测试任务1'; description = '任务描述1'; assigneeId = $ids.userId; priority = 'HIGH'; estimatedHours = 8; startDate = $tStart; dueDate = $tDue; moduleId = $(if ($modIds.Count -ge 4) { $modIds[3] } else { $null }); milestoneId = $msId }
    $ids.task2 = Step '新增任务2' 'Post' '/pm/tasks' @{ projectId = $ids.project; title = '冒烟测试任务2'; description = '任务描述2'; assigneeId = $ids.userId; priority = 'MEDIUM'; estimatedHours = 4; startDate = $tStart; dueDate = $tDue }
    if ($ids.task1) {
        $tp = Query "/pm/tasks/page?pageNum=1&pageSize=10&projectId=$($ids.project)"
        if ($tp.code -eq 200 -and (Get-Records $tp.data).Count -ge 2) { Pass '任务分页查询' ("total={0}" -f $tp.data.total) } else { Fail '任务分页查询' ("code={0}" -f $tp.code) }
        $td = Query "/pm/tasks/$($ids.task1)"
        if ($td.code -eq 200 -and $td.data.title -eq '冒烟测试任务1') { Pass '任务详情查询' } else { Fail '任务详情查询' ("code={0}" -f $td.code) }
        Step '修改任务' 'Put' "/pm/tasks/$($ids.task1)" @{ projectId = $ids.project; title = '冒烟测试任务1-改'; description = '任务描述1-改'; assigneeId = $ids.userId; priority = 'HIGH'; estimatedHours = 8; startDate = $tStart; dueDate = $tDue; moduleId = $(if ($modIds.Count -ge 4) { $modIds[3] } else { $null }); milestoneId = $msId } -AllowNull | Out-Null
        Step '更新任务状态 -> IN_PROGRESS' 'Put' "/pm/tasks/$($ids.task1)/status" @{ status = 'IN_PROGRESS' } -AllowNull | Out-Null
        Step '更新任务进度 -> 50%' 'Put' "/pm/tasks/$($ids.task1)/progress" @{ progress = 50; remark = '完成一半' } -AllowNull | Out-Null
        Step '指派任务' 'Put' "/pm/tasks/$($ids.task1)/assign" @{ assigneeId = $ids.userId } -AllowNull | Out-Null
        $td2 = Query "/pm/tasks/$($ids.task1)"
        if ($td2.code -eq 200 -and $td2.data.status -eq 'IN_PROGRESS' -and [double]$td2.data.progress -eq 50) { Pass '任务状态/进度变更已生效' } else { Fail '任务状态/进度变更已生效' ("status={0} progress={1}" -f $td2.data.status, $td2.data.progress) }

        Step '新增任务评论' 'Post' "/pm/tasks/$($ids.task1)/comments" @{ content = '这是一条冒烟测试评论' } -AllowNull | Out-Null
        $cm = Query "/pm/tasks/$($ids.task1)/comments"
        if ($cm.code -eq 200 -and @($cm.data).Count -ge 1) { Pass '任务评论列表' ("count={0}" -f @($cm.data).Count) } else { Fail '任务评论列表' ("code={0}" -f $cm.code) }
        $logs = Query "/pm/tasks/$($ids.task1)/logs"
        if ($logs.code -eq 200 -and @($logs.data).Count -ge 1) { Pass '任务操作日志' ("count={0}" -f @($logs.data).Count) } else { Fail '任务操作日志' ("code={0}" -f $logs.code) }
        $plogs = Query "/pm/tasks/$($ids.task1)/progress-logs"
        if ($plogs.code -eq 200 -and @($plogs.data).Count -ge 1) { Pass '任务进度日志' ("count={0}" -f @($plogs.data).Count) } else { Fail '任务进度日志' ("code={0}" -f $plogs.code) }

        # 批量操作：优先级
        Step '任务批量修改优先级' 'Put' '/pm/tasks/batch' @{ ids = @($ids.task1); action = 'priority'; value = 'LOW' } -AllowNull | Out-Null
        $td3 = Query "/pm/tasks/$($ids.task1)"
        if ($td3.code -eq 200 -and $td3.data.priority -eq 'LOW') { Pass '批量修改优先级已生效' } else { Fail '批量修改优先级已生效' ("priority={0}" -f $td3.data.priority) }

        $gantt = Query "/pm/tasks/gantt?projectId=$($ids.project)"
        if ($gantt.code -eq 200 -and @($gantt.data).Count -ge 1) { Pass '甘特图数据 /pm/tasks/gantt' ("rows={0}" -f @($gantt.data).Count) } else { Fail '甘特图数据 /pm/tasks/gantt' ("code={0}" -f $gantt.code) }
        $myTasks = Query '/pm/tasks/my?pageNum=1&pageSize=10'
        if ($myTasks.code -eq 200) { Pass '我的任务 /pm/tasks/my' ("total={0}" -f $myTasks.data.total) } else { Fail '我的任务 /pm/tasks/my' ("code={0}" -f $myTasks.code) }

        foreach ($dim in @('status', 'priority', 'assignee', 'module', 'team', 'iteration')) {
            $st = Query "/pm/task-statistics?dimension=$dim&projectId=$($ids.project)"
            if ($st.code -eq 200) { Pass "任务统计维度=$dim" } else { Fail "任务统计维度=$dim" ("code={0} msg={1}" -f $st.code, $st.msg) }
        }
        Test-Download '任务导入模板下载' '/pm/tasks/import-template'
    }

    # 任务依赖
    if ($ids.task1 -and $ids.task2) {
        $ids.dep = Step '新增任务依赖' 'Post' '/pm/dependencies' @{ taskId = $ids.task1; predecessorId = $ids.task2; type = 'FS' }
        if ($ids.dep) {
            $dl = Query "/pm/dependencies?projectId=$($ids.project)"
            if ($dl.code -eq 200 -and (@($dl.data | Where-Object { $_.id -eq $ids.dep }).Count -gt 0)) { Pass '任务依赖列表' } else { Fail '任务依赖列表' ("code={0}" -f $dl.code) }
            Step '删除任务依赖' 'Delete' "/pm/dependencies/$($ids.dep)" -AllowNull | Out-Null
            $ids.dep = $null
        }
        # 跨团队依赖
        if ($ids.teamA -and $ids.teamB) {
            $ids.cross = Step '新增跨团队依赖' 'Post' '/pm/dependencies/cross' @{ projectId = $ids.project; taskId = $ids.task2; fromTeamId = $ids.teamA; toTeamId = $ids.teamB; description = '冒烟测试跨团队依赖'; status = 'PENDING' }
            if ($ids.cross) {
                $cl = Query "/pm/dependencies/cross?projectId=$($ids.project)"
                if ($cl.code -eq 200 -and (@($cl.data | Where-Object { $_.id -eq $ids.cross }).Count -gt 0)) { Pass '跨团队依赖列表' } else { Fail '跨团队依赖列表' ("code={0}" -f $cl.code) }
                Step '确认跨团队依赖' 'Put' "/pm/dependencies/cross/$($ids.cross)/handle?status=CONFIRMED" $null -AllowNull | Out-Null
                Step '删除跨团队依赖' 'Delete' "/pm/dependencies/cross/$($ids.cross)" -AllowNull | Out-Null
                $ids.cross = $null
            }
        }
    }
    $wg = Query '/pm/weight-configs'
    if ($wg.code -eq 200) { Pass '权重配置查询' } else { Fail '权重配置查询' ("code={0}" -f $wg.code) }

    # ==================== 4. 迭代 ====================
    Write-Host "`n===== 五、迭代管理 =====" -ForegroundColor Cyan
    $itStart = $today.ToString('yyyy-MM-dd'); $itEnd = $today.AddDays(14).ToString('yyyy-MM-dd')
    $ids.iter = Step '新增迭代' 'Post' '/pm/iterations' @{ projectId = $ids.project; name = "S1 冒烟迭代-$stamp"; description = '自动化测试迭代'; startDate = $itStart; endDate = $itEnd }
    if ($ids.iter) {
        $iall = Query "/pm/iterations/all?projectId=$($ids.project)"
        if ($iall.code -eq 200 -and (@($iall.data | Where-Object { $_.id -eq $ids.iter }).Count -gt 0)) { Pass '迭代全量列表' } else { Fail '迭代全量列表' ("code={0}" -f $iall.code) }
        $ipage = Query "/pm/iterations/page?pageNum=1&pageSize=10&projectId=$($ids.project)"
        if ($ipage.code -eq 200 -and (Get-Records $ipage.data).Count -ge 1) { Pass '迭代分页查询' } else { Fail '迭代分页查询' ("code={0}" -f $ipage.code) }
        Step '修改迭代' 'Put' "/pm/iterations/$($ids.iter)" @{ projectId = $ids.project; name = "S1 冒烟迭代-$stamp"; description = '自动化测试迭代-改'; startDate = $itStart; endDate = $itEnd } -AllowNull | Out-Null

        if ($ids.task1 -and $ids.task2) {
            Step '绑定任务到迭代（任务1）' 'Post' '/pm/iterations/bind' @{ taskId = $ids.task1; iterationId = $ids.iter; plannedProgress = 100 } -AllowNull | Out-Null
            Step '绑定任务到迭代（任务2）' 'Post' '/pm/iterations/bind' @{ taskId = $ids.task2; iterationId = $ids.iter; plannedProgress = 100 } -AllowNull | Out-Null
            $itTasks = Query "/pm/iterations/$($ids.iter)/tasks"
            if ($itTasks.code -eq 200 -and @($itTasks.data).Count -ge 2) { Pass '迭代任务列表' ("count={0}" -f @($itTasks.data).Count) } else { Fail '迭代任务列表' ("code={0} count={1}" -f $itTasks.code, @($itTasks.data).Count) }
            Step '调整迭代任务计划进度' 'Put' "/pm/iterations/$($ids.iter)/progress" @{ items = @(@{ taskId = $ids.task2; progress = 30 }) } -AllowNull | Out-Null
        }

        Step '发布迭代' 'Post' "/pm/iterations/$($ids.iter)/publish" $null -AllowNull | Out-Null
        $itGet = Query "/pm/iterations/$($ids.iter)"
        if ($itGet.code -eq 200 -and $itGet.data.status -eq 'ongoing') { Pass '迭代发布后状态=ongoing' } else { Fail '迭代发布后状态=ongoing' ("status={0}" -f $itGet.data.status) }
        $cur = Query "/pm/iterations/$($ids.iter)/current"
        if ($cur.code -eq 200) { Pass '迭代当前进度 /current' } else { Fail '迭代当前进度 /current' ("code={0} msg={1}" -f $cur.code, $cur.msg) }
        $pred = Query "/pm/iterations/$($ids.iter)/predicted"
        if ($pred.code -eq 200) { Pass '迭代预测进度 /predicted' } else { Fail '迭代预测进度 /predicted' ("code={0} msg={1}" -f $pred.code, $pred.msg) }
        $met = Query "/pm/iterations/$($ids.iter)/metrics"
        if ($met.code -eq 200) { Pass '迭代度量指标 /metrics' } else { Fail '迭代度量指标 /metrics' ("code={0} msg={1}" -f $met.code, $met.msg) }
        $rep = Query "/pm/iterations/$($ids.iter)/report"
        if ($rep.code -eq 200) { Pass '迭代报告详情 /report' } else { Fail '迭代报告详情 /report' ("code={0} msg={1}" -f $rep.code, $rep.msg) }
        $snaps = Query "/pm/iterations/$($ids.iter)/snapshots"
        if ($snaps.code -eq 200) { Pass '迭代快照 /snapshots' } else { Fail '迭代快照 /snapshots' ("code={0} msg={1}" -f $snaps.code, $snaps.msg) }
        $base = Query "/pm/iterations/$($ids.iter)/baseline"
        if ($base.code -eq 200) { Pass '迭代基线任务 /baseline' } else { Fail '迭代基线任务 /baseline' ("code={0} msg={1}" -f $base.code, $base.msg) }
        $reps = Query "/pm/iterations/reports?projectId=$($ids.project)"
        if ($reps.code -eq 200) { Pass '迭代报告列表 /reports' } else { Fail '迭代报告列表 /reports' ("code={0} msg={1}" -f $reps.code, $reps.msg) }
        Test-Download '导出迭代报告 Excel' "/pm/iterations/$($ids.iter)/report/export"

        Step '撤销发布迭代' 'Post' "/pm/iterations/$($ids.iter)/revoke" $null -AllowNull | Out-Null
        $itGet2 = Query "/pm/iterations/$($ids.iter)"
        if ($itGet2.code -eq 200 -and $itGet2.data.status -eq 'planning') { Pass '迭代撤销后状态=planning' } else { Fail '迭代撤销后状态=planning' ("status={0}" -f $itGet2.data.status) }

        # 基于当前迭代创建下一迭代，并删除
        $nextStart = $today.AddDays(14).ToString('yyyy-MM-dd'); $nextEnd = $today.AddDays(28).ToString('yyyy-MM-dd')
        $ids.iter2 = Step '基于当前迭代创建下一迭代' 'Post' "/pm/iterations/$($ids.iter)/next" @{ projectId = $ids.project; name = "S2 冒烟迭代-$stamp"; description = '下一迭代'; startDate = $nextStart; endDate = $nextEnd }
        if ($ids.iter2) { Step '删除下一迭代' 'Delete' "/pm/iterations/$($ids.iter2)" -AllowNull | Out-Null; $ids.iter2 = $null }
        Step '删除迭代' 'Delete' "/pm/iterations/$($ids.iter)" -AllowNull | Out-Null
        $ids.iter = $null
    }

    # ==================== 5. 反馈 / 文档 / 周报 / 纪要 / 知识库 / 通知 ====================
    Write-Host "`n===== 六、协同管理（反馈/文档/周报/纪要/知识库/通知） =====" -ForegroundColor Cyan
    # 反馈
    $ids.feedback = Step '新增试反馈' 'Post' '/pm/feedbacks' @{ projectId = $ids.project; appName = '云枢平台'; menuName = '项目管理'; content = "冒烟测试反馈内容-$stamp"; feedbackType = 'BUG'; reporter = '自动化测试'; reportUnit = '测试组'; reportTime = (Get-Date).ToString('yyyy-MM-ddTHH:mm:ss'); handleStatus = '待处理'; trackStatus = '未处理' }
    if ($ids.feedback) {
        $fp = Query "/pm/feedbacks/page?pageNum=1&pageSize=10&projectId=$($ids.project)"
        if ($fp.code -eq 200 -and (Get-Records $fp.data).Count -ge 1) { Pass '反馈分页查询' } else { Fail '反馈分页查询' ("code={0}" -f $fp.code) }
        $fd = Query "/pm/feedbacks/$($ids.feedback)"
        if ($fd.code -eq 200) { Pass '反馈详情查询' } else { Fail '反馈详情查询' ("code={0}" -f $fd.code) }
        Step '修改反馈' 'Put' "/pm/feedbacks/$($ids.feedback)" @{ projectId = $ids.project; appName = '云枢平台'; menuName = '项目管理'; content = "冒烟测试反馈内容-改-$stamp"; feedbackType = 'BUG'; reporter = '自动化测试'; reportUnit = '测试组'; reportTime = (Get-Date).ToString('yyyy-MM-ddTHH:mm:ss'); handleStatus = '待处理'; trackStatus = '未处理' } -AllowNull | Out-Null
        Step '更新反馈跟踪状态 -> 处理中' 'Put' "/pm/feedbacks/$($ids.feedback)/track-status" @{ trackStatus = '处理中'; handleStatus = '已安排处理' } -AllowNull | Out-Null
        Test-Download '导出反馈 Excel' "/pm/feedbacks/export?projectId=$($ids.project)"
        Step '删除反馈' 'Delete' "/pm/feedbacks/$($ids.feedback)" -AllowNull | Out-Null
        $ids.feedback = $null
    }

    # 文档（含版本上传/下载/发布/审核/归档）
    $ids.doc = Step '新增文档' 'Post' '/pm/documents' @{ name = "冒烟测试文档-$stamp"; description = '自动化测试文档'; projectId = $ids.project; category = '设计文档'; securityLevel = '内部' }
    if ($ids.doc) {
        Set-Content -LiteralPath $tmpFile -Value "冒烟测试 v1 内容 $stamp" -Encoding UTF8
        $ver1 = Test-Upload '上传文档版本 v1' "/pm/documents/$($ids.doc)/versions" $tmpFile '初版'
        Set-Content -LiteralPath $tmpFile -Value "冒烟测试 v2 内容 $stamp" -Encoding UTF8
        $ver2 = Test-Upload '上传文档版本 v2' "/pm/documents/$($ids.doc)/versions" $tmpFile '第二版'
        $vers = Query "/pm/documents/$($ids.doc)/versions"
        if ($vers.code -eq 200 -and @($vers.data).Count -ge 2) { Pass '文档版本列表' ("count={0}" -f @($vers.data).Count) } else { Fail '文档版本列表' ("code={0}" -f $vers.code) }
        $verList = @($vers.data)
        if ($verList.Count -ge 2) {
            $oldVer = $verList | Sort-Object version | Select-Object -First 1
            if ($oldVer.id) {
                Step '恢复历史版本' 'Post' "/pm/documents/$($ids.doc)/versions/$($oldVer.id)/restore" $null -AllowNull | Out-Null
            }
        }
        Test-Download '下载文档当前版本' "/pm/documents/$($ids.doc)/download"
        Test-Download '下载文档历史版本 v1' "/pm/documents/$($ids.doc)/download?version=1"
        Step '发布文档' 'Put' "/pm/documents/$($ids.doc)/publish" $null -AllowNull | Out-Null
        Step '文档审核（通过）' 'Put' "/pm/documents/$($ids.doc)/review" @{ reviewStatus = 'APPROVED'; reviewComment = '审核通过' } -AllowNull | Out-Null
        $docPage = Query "/pm/documents/page?pageNum=1&pageSize=10&projectId=$($ids.project)"
        if ($docPage.code -eq 200 -and (Get-Records $docPage.data).Count -ge 1) { Pass '文档分页查询' } else { Fail '文档分页查询' ("code={0}" -f $docPage.code) }
        $docDetail = Query "/pm/documents/$($ids.doc)"
        if ($docDetail.code -eq 200) { Pass '文档详情查询' } else { Fail '文档详情查询' ("code={0}" -f $docDetail.code) }
        $notices = Query "/pm/documents/notices?id=$($ids.doc)"
        if ($notices.code -eq 200) { Pass '文档变更通知查询' } else { Fail '文档变更通知查询' ("code={0}" -f $notices.code) }
        Step '归档文档' 'Put' "/pm/documents/$($ids.doc)/archive" $null -AllowNull | Out-Null
        Step '删除文档' 'Delete' "/pm/documents/$($ids.doc)" -AllowNull | Out-Null
        $ids.doc = $null
    }

    # 周报
    $weekStart = $today.AddDays(-(($today.DayOfWeek.value__ + 6) % 7))
    $weekEnd = $weekStart.AddDays(6)
    $ids.weekly = Step '新增周报' 'Post' '/pm/weekly-reports' @{ projectId = $ids.project; weekStart = $weekStart.ToString('yyyy-MM-dd'); weekEnd = $weekEnd.ToString('yyyy-MM-dd'); content = '本周完成冒烟测试'; planContent = '下周继续'; riskContent = '无' }
    if ($ids.weekly) {
        $wp = Query "/pm/weekly-reports/page?pageNum=1&pageSize=10&projectId=$($ids.project)"
        if ($wp.code -eq 200 -and (Get-Records $wp.data).Count -ge 1) { Pass '周报分页查询' } else { Fail '周报分页查询' ("code={0}" -f $wp.code) }
        $wd = Query "/pm/weekly-reports/$($ids.weekly)"
        if ($wd.code -eq 200) { Pass '周报详情查询' } else { Fail '周报详情查询' ("code={0}" -f $wd.code) }
        Step '修改周报' 'Put' "/pm/weekly-reports/$($ids.weekly)" @{ projectId = $ids.project; weekStart = $weekStart.ToString('yyyy-MM-dd'); weekEnd = $weekEnd.ToString('yyyy-MM-dd'); content = '本周完成冒烟测试-改'; planContent = '下周继续'; riskContent = '无' } -AllowNull | Out-Null
        Step '提交周报' 'Put' "/pm/weekly-reports/$($ids.weekly)/submit" $null -AllowNull | Out-Null
        Step '审批周报' 'Put' "/pm/weekly-reports/$($ids.weekly)/approve" @{ status = 'APPROVED'; comment = '同意' } -AllowNull | Out-Null
        Expect-Fail '已通过周报不可删除（业务规则）' 'Delete' "/pm/weekly-reports/$($ids.weekly)"
        $script:info.Add("周报 id=$($ids.weekly) 审批通过后按业务规则保留，测试结束后已通过 SQL 清理")
        $draftWeekly = Step '新增周报草稿（用于验证删除）' 'Post' '/pm/weekly-reports' @{ projectId = $ids.project; weekStart = $weekStart.AddDays(-7).ToString('yyyy-MM-dd'); weekEnd = $weekEnd.AddDays(-7).ToString('yyyy-MM-dd'); content = '草稿周报'; planContent = '计划'; riskContent = '无' }
        if ($draftWeekly) { Step '删除周报草稿' 'Delete' "/pm/weekly-reports/$draftWeekly" -AllowNull | Out-Null }
    }

    # 会议纪要
    $ids.minutes = Step '新增会议纪要' 'Post' '/pm/minutes' @{ projectId = $ids.project; title = "冒烟测试纪要-$stamp"; meetingTime = (Get-Date).ToString('yyyy-MM-ddTHH:mm:ss'); location = '3F 会议室'; attendees = 'admin,测试员'; content = '会议内容'; decisions = '决策事项' }
    if ($ids.minutes) {
        $mp = Query "/pm/minutes/page?pageNum=1&pageSize=10&projectId=$($ids.project)"
        if ($mp.code -eq 200 -and (Get-Records $mp.data).Count -ge 1) { Pass '纪要分页查询' } else { Fail '纪要分页查询' ("code={0}" -f $mp.code) }
        $md = Query "/pm/minutes/$($ids.minutes)"
        if ($md.code -eq 200) { Pass '纪要详情查询' } else { Fail '纪要详情查询' ("code={0}" -f $md.code) }
        Step '修改会议纪要' 'Put' "/pm/minutes/$($ids.minutes)" @{ projectId = $ids.project; title = "冒烟测试纪要-$stamp-改"; meetingTime = (Get-Date).ToString('yyyy-MM-ddTHH:mm:ss'); location = '3F 会议室'; attendees = 'admin,测试员'; content = '会议内容-改'; decisions = '决策事项' } -AllowNull | Out-Null
        Step '删除会议纪要' 'Delete' "/pm/minutes/$($ids.minutes)" -AllowNull | Out-Null
        $ids.minutes = $null
    }

    # 知识库
    $ids.category = Step '新增知识分类' 'Post' '/pm/knowledge/categories' @{ name = "冒烟测试分类-$stamp"; sortOrder = 99 }
    if ($ids.category) {
        $cl = Query '/pm/knowledge/categories'
        if ($cl.code -eq 200 -and (@($cl.data | Where-Object { $_.id -eq $ids.category }).Count -gt 0)) { Pass '知识分类列表' } else { Fail '知识分类列表' ("code={0}" -f $cl.code) }
        Step '修改知识分类' 'Put' "/pm/knowledge/categories/$($ids.category)" @{ name = "冒烟测试分类-$stamp-改"; sortOrder = 98 } -AllowNull | Out-Null
        $ids.article = Step '新增知识文章' 'Post' '/pm/knowledge/articles' @{ categoryId = $ids.category; title = "冒烟测试文章-$stamp"; content = '这是一篇自动化冒烟测试文章内容'; status = 1 }
        if ($ids.article) {
            $ap = Query "/pm/knowledge/articles/page?pageNum=1&pageSize=10&categoryId=$($ids.category)"
            if ($ap.code -eq 200 -and (Get-Records $ap.data).Count -ge 1) { Pass '知识文章分页查询' } else { Fail '知识文章分页查询' ("code={0}" -f $ap.code) }
            $ad = Query "/pm/knowledge/articles/$($ids.article)"
            if ($ad.code -eq 200) { Pass '知识文章详情查询' } else { Fail '知识文章详情查询' ("code={0}" -f $ad.code) }
            Step '知识文章点赞' 'Post' "/pm/knowledge/articles/$($ids.article)/like" $null -AllowNull | Out-Null
            Step '修改知识文章' 'Put' "/pm/knowledge/articles/$($ids.article)" @{ categoryId = $ids.category; title = "冒烟测试文章-$stamp-改"; content = '这是一篇自动化冒烟测试文章内容-改'; status = 1 } -AllowNull | Out-Null
            Step '删除知识文章' 'Delete' "/pm/knowledge/articles/$($ids.article)" -AllowNull | Out-Null
            $ids.article = $null
        }
        Step '删除知识分类' 'Delete' "/pm/knowledge/categories/$($ids.category)" -AllowNull | Out-Null
        $ids.category = $null
    }

    # 通知
    $uc = Query '/pm/notifications/unread-count'
    if ($uc.code -eq 200) { Pass '未读通知数查询' ("count={0}" -f $uc.data) } else { Fail '未读通知数查询' ("code={0}" -f $uc.code) }
    $np = Query '/pm/notifications/page?pageNum=1&pageSize=10'
    if ($np.code -eq 200) { Pass '通知分页查询' ("total={0}" -f $np.data.total) } else { Fail '通知分页查询' ("code={0}" -f $np.code) }
    $recs = Get-Records $np.data
    if ($recs.Count -ge 1) {
        Step '单条通知标记已读' 'Put' "/pm/notifications/$($recs[0].id)/read" $null -AllowNull | Out-Null
    }
    Step '全部通知标记已读' 'Put' '/pm/notifications/read-all' $null -AllowNull | Out-Null
    $uc2 = Query '/pm/notifications/unread-count'
    if ($uc2.code -eq 200 -and [int]$uc2.data -eq 0) { Pass '全部已读后未读数为 0' } else { Fail '全部已读后未读数为 0' ("count={0}" -f $uc2.data) }

    # ==================== 6. 会议室 / 预约 / 配置 ====================
    Write-Host "`n===== 七、会议管理 =====" -ForegroundColor Cyan
    $cfgGet = Query '/pm/meeting/config'
    if ($cfgGet.code -eq 200) { Pass '会议配置查询' ("items={0}" -f @($cfgGet.data).Count) } else { Fail '会议配置查询' ("code={0}" -f $cfgGet.code) }
    if ($cfgGet.code -eq 200 -and @($cfgGet.data).Count -gt 0) {
        $items = @($cfgGet.data | ForEach-Object { @{ configKey = $_.configKey; configValue = $_.configValue; configName = $_.configName; description = $_.description } })
        Step '会议配置保存（原值回写）' 'Put' '/pm/meeting/config' @{ items = $items } -AllowNull | Out-Null
    }
    $ids.room = Step '新增会议室' 'Post' '/pm/meeting/rooms' @{ name = $roomName; capacity = 8; building = 'A座'; floor = '3F'; openStart = '08:00:00'; openEnd = '20:00:00'; equipments = '投影,白板'; status = 'ACTIVE'; description = '冒烟测试会议室' }
    if ($ids.room) {
        $rp = Query "/pm/meeting/rooms/page?pageNum=1&pageSize=10&name=$([uri]::EscapeDataString($roomName))"
        if ($rp.code -eq 200 -and (Get-Records $rp.data).Count -ge 1) { Pass '会议室分页查询' } else { Fail '会议室分页查询' ("code={0}" -f $rp.code) }
        $ra = Query '/pm/meeting/rooms/active'
        if ($ra.code -eq 200 -and (@($ra.data | Where-Object { $_.id -eq $ids.room }).Count -gt 0)) { Pass '可用会议室列表' } else { Fail '可用会议室列表' ("code={0}" -f $ra.code) }
        $rd = Query "/pm/meeting/rooms/$($ids.room)"
        if ($rd.code -eq 200) { Pass '会议室详情查询' } else { Fail '会议室详情查询' ("code={0}" -f $rd.code) }
        Step '修改会议室' 'Put' "/pm/meeting/rooms/$($ids.room)" @{ name = $roomName; capacity = 10; building = 'A座'; floor = '3F'; openStart = '08:00:00'; openEnd = '20:00:00'; equipments = '投影,白板,视频会议'; status = 'ACTIVE'; description = '冒烟测试会议室-改' } -AllowNull | Out-Null

        $bookDay = $today.AddDays(3).ToString('yyyy-MM-dd')
        $sTime = "${bookDay}T10:00:00"; $eTime = "${bookDay}T11:00:00"
        $ids.reservation = Step '新增会议预约' 'Post' '/pm/meeting/reservations' @{ roomId = $ids.room; startTime = $sTime; endTime = $eTime; subject = '冒烟测试会议预约'; attendees = 'admin,测试员'; remark = '自动化测试' }
        if ($ids.reservation) {
            $rvp = Query "/pm/meeting/reservations/page?pageNum=1&pageSize=10&roomId=$($ids.room)"
            if ($rvp.code -eq 200 -and (Get-Records $rvp.data).Count -ge 1) { Pass '预约分页查询' } else { Fail '预约分页查询' ("code={0}" -f $rvp.code) }
            $rvd = Query "/pm/meeting/reservations/$($ids.reservation)"
            if ($rvd.code -eq 200) { Pass '预约详情查询' } else { Fail '预约详情查询' ("code={0}" -f $rvd.code) }
            $sch = Query "/pm/meeting/reservations/schedule?roomId=$($ids.room)&date=$bookDay"
            if ($sch.code -eq 200) { Pass '会议室日程查询' } else { Fail '会议室日程查询' ("code={0} msg={1}" -f $sch.code, $sch.msg) }
            Expect-Fail '同一时段重复预约应被拒绝' 'Post' '/pm/meeting/reservations' @{ roomId = $ids.room; startTime = $sTime; endTime = $eTime; subject = '冲突预约'; attendees = 'admin' }
            Step '修改预约（改时间到14:00-15:00）' 'Put' "/pm/meeting/reservations/$($ids.reservation)" @{ roomId = $ids.room; startTime = "${bookDay}T14:00:00"; endTime = "${bookDay}T15:00:00"; subject = '冒烟测试会议预约-改'; attendees = 'admin,测试员'; remark = '自动化测试-改' } -AllowNull | Out-Null
            Step '取消预约' 'Put' "/pm/meeting/reservations/$($ids.reservation)/cancel" $null -AllowNull | Out-Null
            $rvd2 = Query "/pm/meeting/reservations/$($ids.reservation)"
            if ($rvd2.code -eq 200 -and $rvd2.data.status -eq 'CANCELLED') { Pass '取消预约后状态=CANCELLED' } else { Fail '取消预约后状态=CANCELLED' ("status={0}" -f $rvd2.data.status) }
            $ids.reservation = $null
        }
        Step '删除会议室' 'Delete' "/pm/meeting/rooms/$($ids.room)" -AllowNull | Out-Null
        $ids.room = $null
    }

    # ==================== 7. 工作台 ====================
    Write-Host "`n===== 八、工作台 =====`n" -ForegroundColor Cyan
    $ov = Query '/pm/dashboard/overview'
    if ($ov.code -eq 200) { Pass '工作台总览 /overview' } else { Fail '工作台总览 /overview' ("code={0} msg={1}" -f $ov.code, $ov.msg) }
    $mt = Query '/pm/dashboard/my-tasks?pageNum=1&pageSize=8'
    if ($mt.code -eq 200) { Pass '工作台我的任务 /my-tasks' } else { Fail '工作台我的任务 /my-tasks' ("code={0} msg={1}" -f $mt.code, $mt.msg) }
    $ct = Query '/pm/dashboard/completed-tasks?pageNum=1&pageSize=8'
    if ($ct.code -eq 200) { Pass '工作台已完成任务 /completed-tasks' } else { Fail '工作台已完成任务 /completed-tasks' ("code={0} msg={1}" -f $ct.code, $ct.msg) }
    $act = Query '/pm/dashboard/activities?limit=12'
    if ($act.code -eq 200) { Pass '工作台动态 /activities' } else { Fail '工作台动态 /activities' ("code={0} msg={1}" -f $act.code, $act.msg) }
    $tl = Query '/pm/dashboard/team-load'
    if ($tl.code -eq 200) { Pass '团队负载 /team-load' } else { Fail '团队负载 /team-load' ("code={0} msg={1}" -f $tl.code, $tl.msg) }
}
catch {
    Fail '脚本执行异常中断' $_.Exception.Message
}
finally {
    Write-Host "`n===== 清理测试数据 =====" -ForegroundColor Yellow
    # 1. 任务删除（先解绑依赖/迭代已删）
    if ($ids.task1) { $r = Call-Api -Method 'Delete' -Path "/pm/tasks/$($ids.task1)"; Write-Host "清理任务1: code=$($r.code) $($r.msg)" }
    if ($ids.task2) { $r = Call-Api -Method 'Delete' -Path "/pm/tasks/$($ids.task2)"; Write-Host "清理任务2: code=$($r.code) $($r.msg)" }
    if ($ids.iter) { $r = Call-Api -Method 'Delete' -Path "/pm/iterations/$($ids.iter)"; Write-Host "清理迭代: code=$($r.code) $($r.msg)" }
    if ($ids.iter2) { $r = Call-Api -Method 'Delete' -Path "/pm/iterations/$($ids.iter2)"; Write-Host "清理下一迭代: code=$($r.code) $($r.msg)" }
    if ($ids.project) {
        $msL = Query "/pm/milestones?projectId=$($ids.project)"
        foreach ($m in @($msL.data)) { if ($m.id) { Call-Api -Method 'Delete' -Path "/pm/milestones/$($m.id)" | Out-Null } }
        if ($modIds -and $modIds.Count -gt 0) {
            for ($i = $modIds.Count - 1; $i -ge 0; $i--) { $r = Call-Api -Method 'Delete' -Path "/pm/modules/$($modIds[$i])"; Write-Host "清理模块$($modIds[$i]): code=$($r.code) $($r.msg)" }
        }
        $r = Call-Api -Method 'Delete' -Path "/pm/projects/$($ids.project)"
        Write-Host "清理项目: code=$($r.code) $($r.msg)"
    }
    if ($ids.doc) { $r = Call-Api -Method 'Delete' -Path "/pm/documents/$($ids.doc)"; Write-Host "清理文档: code=$($r.code) $($r.msg)" }
    if ($ids.feedback) { $r = Call-Api -Method 'Delete' -Path "/pm/feedbacks/$($ids.feedback)"; Write-Host "清理反馈: code=$($r.code) $($r.msg)" }
    if ($ids.minutes) { $r = Call-Api -Method 'Delete' -Path "/pm/minutes/$($ids.minutes)"; Write-Host "清理纪要: code=$($r.code) $($r.msg)" }
    if ($ids.article) { $r = Call-Api -Method 'Delete' -Path "/pm/knowledge/articles/$($ids.article)"; Write-Host "清理文章: code=$($r.code) $($r.msg)" }
    if ($ids.category) { $r = Call-Api -Method 'Delete' -Path "/pm/knowledge/categories/$($ids.category)"; Write-Host "清理知识分类: code=$($r.code) $($r.msg)" }
    if ($ids.reservation) { $r = Call-Api -Method 'Put' -Path "/pm/meeting/reservations/$($ids.reservation)/cancel" -Body @{}; Write-Host "清理预约(取消): code=$($r.code) $($r.msg)" }
    if ($ids.room) { $r = Call-Api -Method 'Delete' -Path "/pm/meeting/rooms/$($ids.room)"; Write-Host "清理会议室: code=$($r.code) $($r.msg)" }
    if ($ids.weekly) { $r = Call-Api -Method 'Delete' -Path "/pm/weekly-reports/$($ids.weekly)"; Write-Host "清理周报: code=$($r.code) $($r.msg)" }
    if ($ids.teamA) { $r = Call-Api -Method 'Delete' -Path "/system/team/$($ids.teamA)"; Write-Host "清理团队A: code=$($r.code) $($r.msg)" }
    if ($ids.teamB) { $r = Call-Api -Method 'Delete' -Path "/system/team/$($ids.teamB)"; Write-Host "清理团队B: code=$($r.code) $($r.msg)" }
    if ($ids.role) { $r = Call-Api -Method 'Delete' -Path "/system/role/$($ids.role)"; Write-Host "清理角色: code=$($r.code) $($r.msg)" }
    if ($ids.menu) { $r = Call-Api -Method 'Delete' -Path "/system/menu/$($ids.menu)"; Write-Host "清理菜单: code=$($r.code) $($r.msg)" }
    if ($ids.dept) { $r = Call-Api -Method 'Delete' -Path "/system/dept/$($ids.dept)"; Write-Host "清理部门: code=$($r.code) $($r.msg)" }
    Remove-Item -LiteralPath $tmpFile -ErrorAction SilentlyContinue

    Write-Host "`n================ 测试汇总 ================" -ForegroundColor Cyan
    Write-Host ("通过: {0}  失败: {1}  合计: {2}" -f $script:pass, $script:fail, ($script:pass + $script:fail))
    if ($script:fail -gt 0) { Write-Host "失败用例：" -ForegroundColor Red; $script:results | Where-Object { $_.Result -eq 'FAIL' } | ForEach-Object { Write-Host (" - {0}: {1}" -f $_.Case, $_.Detail) -ForegroundColor Red } }
    if ($script:info.Count -gt 0) { Write-Host "备注："; $script:info | ForEach-Object { Write-Host " - $_" } }
    # 导出结果为 CSV 便于查阅
    $outCsv = Join-Path $PSScriptRoot "smoke-test-result-$stamp.csv"
    $script:results | Export-Csv -Path $outCsv -NoTypeInformation -Encoding UTF8
    Write-Host "结果明细: $outCsv"
    exit $(if ($script:fail -gt 0) { 1 } else { 0 })
}