cmake_minimum_required(VERSION 3.16)
project(GameSimulationEngine LANGUAGES CXX)

set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)
set(CMAKE_AUTOMOC ON)

find_package(QT NAMES Qt6 Qt5 REQUIRED COMPONENTS Widgets Svg Network)
find_package(Qt${QT_VERSION_MAJOR} REQUIRED COMPONENTS Widgets Svg Network)

add_executable(GameSimulationEngine WIN32 MACOSX_BUNDLE
    src/main.cpp
    src/splashwindow.h
    src/splashwindow.cpp
    src/capability/capabilityitem.h
    src/capability/capabilityprobe.h
    src/capability/capabilityprobe.cpp
    src/capability/capabilityrow.h
    src/capability/capabilityrow.cpp
    src/capability/capabilitywindow.h
    src/capability/capabilitywindow.cpp
    src/env/envpack.h
    src/env/envcatalog.h
    src/env/envcatalog.cpp
    src/env/envstore.h
    src/env/envstore.cpp
    src/env/envdownloader.h
    src/env/envdownloader.cpp
    src/env/envsetupwindow.h
    src/env/envsetupwindow.cpp
    src/game/steamlauncher.h
    src/game/steamlauncher.cpp
    src/game/gamepickerwindow.h
    src/game/gamepickerwindow.cpp
)

target_include_directories(GameSimulationEngine PRIVATE ${CMAKE_CURRENT_SOURCE_DIR}/src)

target_link_libraries(GameSimulationEngine PRIVATE
    Qt${QT_VERSION_MAJOR}::Widgets
    Qt${QT_VERSION_MAJOR}::Svg
    Qt${QT_VERSION_MAJOR}::Network
)

# 图标矢量源：仓库根目录的 assets/icon.svg（与手机端同一份几何）
set(APP_ICON_SVG "${CMAKE_CURRENT_SOURCE_DIR}/../assets/icon.svg")
target_compile_definitions(GameSimulationEngine PRIVATE
    APP_ICON_SVG_PATH="${APP_ICON_SVG}"
)
