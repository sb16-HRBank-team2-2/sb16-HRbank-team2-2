package com.codeit.hrbank.exception;

// 실패 전이가 거부된 경우에만 새 로그를 정리할 수 있도록 구분한다.
public class BackupFailureTransitionException extends IllegalStateException {

  public BackupFailureTransitionException() {
    super("진행 중인 백업만 실패 처리할 수 있습니다.");
  }
}
