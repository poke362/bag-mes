$ErrorActionPreference = "Stop"
$maven = "C:\Users\17953\OneDrive\文档\deepseek-harness\default-workspace\bag-mes\tools\apache-maven-3.9.9\bin\mvn.cmd"
if (-not (Test-Path $maven)) {
    # 如果 Maven 已在 PATH 中，直接使用
    $maven = "mvn"
}
& $maven spring-boot:run
