#!/bin/bash

# ChargeFit 测试运行脚本
# 用法: ./run_tests.sh [选项]
# 选项:
#   unit      - 只运行单元测试
#   all       - 运行所有测试（包括仪器测试）
#   coverage  - 运行测试并生成覆盖率报告

set -e

echo "=========================================="
echo "     ChargeFit 测试套件"
echo "=========================================="

cd "$(dirname "$0")"

# 检查参数
MODE=${1:-unit}

case $MODE in
    unit)
        echo ""
        echo "🧪 运行单元测试..."
        echo "------------------------------------------"
        ./gradlew test --tests "com.chargefit.domain.usecase.*" \
                       --tests "com.chargefit.domain.model.*" \
                       --tests "com.chargefit.ui.home.*" \
                       --tests "com.chargefit.data.repository.*"
        
        echo ""
        echo "✅ 单元测试完成!"
        echo ""
        echo "测试结果位置:"
        echo "  - HTML报告: app/build/reports/tests/testDebugUnitTest/index.html"
        echo "  - XML结果: app/build/test-results/testDebugUnitTest/"
        ;;
    
    all)
        echo ""
        echo "🧪 运行单元测试..."
        echo "------------------------------------------"
        ./gradlew test
        
        echo ""
        echo "📱 运行仪器测试..."
        echo "------------------------------------------"
        ./gradlew connectedAndroidTest
        
        echo ""
        echo "✅ 所有测试完成!"
        ;;
    
    coverage)
        echo ""
        echo "📊 运行测试并生成覆盖率报告..."
        echo "------------------------------------------"
        ./gradlew testDebugUnitTestCoverage
        
        echo ""
        echo "✅ 覆盖率报告生成完成!"
        echo ""
        echo "报告位置:"
        echo "  - HTML报告: app/build/reports/jacoco/testDebugUnitTestCoverage/html/index.html"
        ;;
    
    *)
        echo "用法: ./run_tests.sh [unit|all|coverage]"
        echo ""
        echo "选项说明:"
        echo "  unit     - 运行单元测试 (默认)"
        echo "  all      - 运行所有测试"
        echo "  coverage - 生成测试覆盖率报告"
        exit 1
        ;;
esac

echo ""
echo "=========================================="
echo "测试运行完成"
echo "=========================================="
